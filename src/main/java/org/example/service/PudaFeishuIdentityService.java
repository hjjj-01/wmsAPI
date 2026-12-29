package org.example.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class PudaFeishuIdentityService {
    private static final String TOKEN_URL = "https://open.feishu.cn/open-apis/authen/v2/oauth/token";
    private static final String USER_URL = "https://open.feishu.cn/open-apis/authen/v1/user_info";
    private static final String SESSION_PREFIX = "puda:feishu:session:";
    private static final long SESSION_MINUTES = 30;
    private final StringRedisTemplate redisTemplate;
    private final RestTemplate http;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final boolean enabled;
    private final String appId;
    private final String appSecret;

    public PudaFeishuIdentityService(
            StringRedisTemplate redisTemplate,
            RestTemplateBuilder builder,
            @Value("${puda.feishu.enabled:false}") boolean enabled,
            @Value("${puda.feishu.app-id:${PUDA_FEISHU_APP_ID:${feishu.timing-attendance.app-id:${FEISHU_APP_ID:}}}}") String appId,
            @Value("${puda.feishu.app-secret:${PUDA_FEISHU_APP_SECRET:${feishu.timing-attendance.app-secret:${FEISHU_APP_SECRET:}}}}") String appSecret) {
        this.redisTemplate = redisTemplate;
        this.http = builder.setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(10)).build();
        this.enabled = enabled;
        this.appId = appId.trim();
        this.appSecret = appSecret.trim();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getAppId() {
        if (!StringUtils.hasText(appId) || !StringUtils.hasText(appSecret)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "尚未配置PDA登记飞书应用");
        }
        return appId;
    }

    public Map<String, Object> login(String code) {
        if (!enabled) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前使用手动登记，飞书身份识别暂未启用");
        }
        getAppId();
        if (!StringUtils.hasText(code) || code.length() > 4096) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "未获取到飞书授权码");
        }

        Map<String, String> body = new HashMap<>();
        body.put("grant_type", "authorization_code");
        body.put("client_id", appId);
        body.put("client_secret", appSecret);
        body.put("code", code);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        JsonNode token = exchangeToken(body, headers);
        String accessToken = token.path("access_token").asText("");
        int tokenCode = token.path("code").asInt(-1);
        if (tokenCode != 0 || !StringUtils.hasText(accessToken)) {
            throw authorizationFailure(tokenCode);
        }

        HttpHeaders userHeaders = new HttpHeaders();
        userHeaders.setBearerAuth(accessToken);
        JsonNode user = loadUser(userHeaders);
        String name = user.path("data").path("name").asText("").trim();
        String openId = user.path("data").path("open_id").asText("").trim();
        int userCode = user.path("code").asInt(-1);
        if (userCode != 0 || !StringUtils.hasText(name)
                || name.length() > 255 || !StringUtils.hasText(openId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "未获取到飞书姓名" + errorCodeText(userCode) + "，请联系管理员检查应用及用户状态");
        }

        String sessionToken = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(SESSION_PREFIX + sessionToken, name, SESSION_MINUTES, TimeUnit.MINUTES);
        Map<String, Object> result = new HashMap<>();
        result.put("name", name);
        result.put("token", sessionToken);
        return result;
    }

    public String requireName(String sessionToken) {
        if (!StringUtils.hasText(sessionToken) || !sessionToken.matches("[0-9a-f-]{36}")) {
            throw authenticationRequired();
        }
        String name = redisTemplate.opsForValue().get(SESSION_PREFIX + sessionToken);
        if (!StringUtils.hasText(name)) {
            throw authenticationRequired();
        }
        return name;
    }

    private JsonNode exchangeToken(Map<String, String> body, HttpHeaders headers) {
        try {
            JsonNode response = http.postForObject(TOKEN_URL, new HttpEntity<>(body, headers), JsonNode.class);
            if (response == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "飞书授权服务返回空响应");
            }
            return response;
        } catch (RestClientResponseException e) {
            int code = -1;
            try {
                code = objectMapper.readTree(e.getResponseBodyAsString()).path("code").asInt(-1);
            } catch (Exception ignored) {
                // 非 JSON 错误响应使用通用提示。
            }
            throw authorizationFailure(code);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "飞书授权服务请求失败，请稍后重试");
        }
    }

    private JsonNode loadUser(HttpHeaders headers) {
        try {
            JsonNode response = http.exchange(USER_URL, HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class).getBody();
            if (response == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "飞书用户服务返回空响应");
            }
            return response;
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "获取飞书姓名失败，请稍后重试");
        }
    }

    private ResponseStatusException authenticationRequired() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "飞书身份已失效，请重新扫码");
    }

    private ResponseStatusException authorizationFailure(int code) {
        String hint;
        switch (code) {
            case 20002:
            case 20024:
            case 20048:
                hint = "请检查飞书应用的 App ID 和 App Secret";
                break;
            case 20009:
            case 20069:
                hint = "请检查应用是否已安装、启用并发布";
                break;
            case 20010:
                hint = "当前员工没有该飞书应用的使用权限";
                break;
            case 20003:
            case 20004:
            case 20065:
                hint = "授权码无效或已失效，请重新扫码";
                break;
            case 20071:
                hint = "请检查应用的重定向 URL";
                break;
            default:
                hint = "请重新扫码或联系管理员";
        }
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "飞书授权失败" + errorCodeText(code) + "，" + hint);
    }

    private String errorCodeText(int code) {
        return code > 0 ? "（错误码 " + code + "）" : "";
    }
}
