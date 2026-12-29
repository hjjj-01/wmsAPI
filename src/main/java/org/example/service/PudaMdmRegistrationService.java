package org.example.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.PudaPdaRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class PudaMdmRegistrationService {
    private static final Duration RING_COOLDOWN = Duration.ofMinutes(2);
    private static final DefaultRedisScript<Long> RELEASE_RING_SLOT = new DefaultRedisScript<>(
            "if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]) end return 0", Long.class);
    private final PudaService registrationService;
    private final StringRedisTemplate redis;
    private final RestTemplate http;
    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final String endpoint;
    private final String token;
    private final Object[] registrationLocks = new Object[64];

    public PudaMdmRegistrationService(
            PudaService registrationService,
            StringRedisTemplate redis,
            RestTemplateBuilder builder,
            ObjectMapper objectMapper,
            @Value("${puda.mdm.enabled:false}") boolean enabled,
            @Value("${puda.mdm.endpoint:http://127.0.0.1:8787/api/pda-registration}") String endpoint,
            @Value("${puda.mdm.token:${PUDA_MDM_TOKEN:}}") String token) {
        this.registrationService = registrationService;
        this.redis = redis;
        this.http = builder.setConnectTimeout(Duration.ofSeconds(2))
                .setReadTimeout(Duration.ofSeconds(3)).build();
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.endpoint = endpoint.trim();
        this.token = token.trim();
        for (int i = 0; i < registrationLocks.length; i++) {
            registrationLocks[i] = new Object();
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 启用联动后，数据库登记成功即触发设备指令，手动登记不需要额外授权码。
     * 同一服务实例内，按 PDA 编号串行化登记与联动，避免取走、归还指令相互覆盖。
     */
    public Map<String, Object> commit(PudaPdaRecord record) {
        Map<String, Object> result = new HashMap<>();
        result.put("message", "success");
        if (!enabled) {
            registrationService.pdaCommit(record);
            return result;
        }

        int pdaNo;
        try {
            pdaNo = Integer.parseInt(record.getPdaNo().trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException("PDA编号不存在!");
        }
        synchronized (registrationLocks[Math.floorMod(pdaNo, registrationLocks.length)]) {
            registrationService.pdaCommit(record);
            result.put("mdm", notifyMdm(record));
            return result;
        }
    }

    public Map<String, Object> ring(PudaPdaRecord record) {
        if (!enabled || token.length() < 32 || !isLocalEndpoint()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MDM响铃尚未配置");
        }
        String pdaNo = String.valueOf(Integer.parseInt(registrationService.requireStationPdaNo(record).trim()));
        String key = "puda:mdm:ring:" + pdaNo;
        String reservation = UUID.randomUUID().toString();
        if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key, reservation, RING_COOLDOWN))) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "同一台PDA每两分钟只能响铃一次");
        }

        Map<String, String> body = new HashMap<>();
        body.put("pdaNo", pdaNo);
        body.put("action", "ring");
        body.put("operator", StringUtils.hasText(record.getOperator()) ? record.getOperator().trim() : "PDA登记页面");
        try {
            String commandId = dispatch(body);
            if (!StringUtils.hasText(commandId)) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "MDM未返回响铃指令编号，请在MDM后台确认");
            }
            Map<String, Object> result = status("sent", "已下发响铃指令，等待PDA执行");
            result.put("commandId", commandId);
            return result;
        } catch (RestClientResponseException e) {
            // 明确拒绝的请求没有下发指令。超时或服务异常时保留冷却，以免重复发铃。
            if (e.getRawStatusCode() >= 400 && e.getRawStatusCode() < 500) {
                redis.execute(RELEASE_RING_SLOT, Collections.singletonList(key), reservation);
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, readMdmError(e, "MDM响铃失败，请稍后重试"));
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "响铃指令下发结果未知，请在MDM后台确认");
        }
    }

    private Map<String, Object> notifyMdm(PudaPdaRecord record) {
        if (token.length() < 32 || !isLocalEndpoint()) {
            return status("failed", "MDM登记联动尚未正确配置");
        }

        Map<String, String> body = new HashMap<>();
        body.put("pdaNo", record.getPdaNo());
        body.put("action", record.getAction());
        body.put("operator", record.getOperator());
        try {
            String commandId = dispatch(body);
            if (!StringUtils.hasText(commandId)) {
                return status("failed", "MDM未返回指令编号，请在MDM后台确认");
            }
            Map<String, Object> result = status("sent", "已下发设备指令，等待设备执行");
            result.put("commandId", commandId);
            return result;
        } catch (RestClientResponseException e) {
            return status("failed", readMdmError(e, "MDM登记联动失败，请在MDM后台确认"));
        } catch (RestClientException e) {
            return status("failed", "MDM指令下发结果未知，请在MDM后台确认");
        }
    }

    private String dispatch(Map<String, String> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        JsonNode response = http.postForObject(endpoint, new HttpEntity<>(body, headers), JsonNode.class);
        return response == null ? "" : response.path("commandId").asText("");
    }

    private String readMdmError(RestClientResponseException e, String fallback) {
        try {
            JsonNode error = objectMapper.readTree(e.getResponseBodyAsString());
            String message = error.path("message").asText("");
            return StringUtils.hasText(message) ? message : fallback;
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private boolean isLocalEndpoint() {
        try {
            URI uri = URI.create(endpoint);
            return "http".equals(uri.getScheme())
                    && "127.0.0.1".equals(uri.getHost())
                    && uri.getUserInfo() == null
                    && "/api/pda-registration".equals(uri.getPath())
                    && uri.getQuery() == null && uri.getFragment() == null;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private Map<String, Object> status(String status, String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("status", status);
        result.put("message", message);
        return result;
    }
}
