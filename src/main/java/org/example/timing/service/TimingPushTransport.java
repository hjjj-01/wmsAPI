package org.example.timing.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

@Component
public class TimingPushTransport {
    private final RestTemplate http;
    private final ObjectMapper mapper;
    private final String webhook;
    private final String chatId;
    private final String baseUrl;
    private final String appId;
    private final String appSecret;
    private String token;
    private long tokenExpiresAt;
    private long nextMessageAt;

    public TimingPushTransport(RestTemplateBuilder builder, ObjectMapper mapper,
            @Value("${timing.attendance-push.webhook:${TIMING_ATTENDANCE_WEBHOOK:}}") String webhook,
            @Value("${timing.attendance-push.chat-id:${TIMING_ATTENDANCE_CHAT_ID:oc_44ca5c1082fa96b2dbdaa69caddb64d9}}") String chatId,
            @Value("${feishu.timing-attendance.base-url:${FEISHU_BASE_URL:https://open.feishu.cn/open-apis}}") String baseUrl,
            @Value("${feishu.timing-attendance.app-id:${FEISHU_APP_ID:}}") String appId,
            @Value("${feishu.timing-attendance.app-secret:${FEISHU_APP_SECRET:}}") String appSecret) {
        http = builder.setConnectTimeout(Duration.ofSeconds(5)).setReadTimeout(Duration.ofSeconds(15)).build();
        this.mapper = mapper;
        this.webhook = webhook.trim();
        this.chatId = chatId.trim();
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.appId = appId.trim();
        this.appSecret = appSecret.trim();
    }

    public void ensureConfigured(String type) {
        if ("daily".equals(type) && webhook.isEmpty()) throw new IllegalStateException("未配置未登记名单工作流 webhook");
        if ("overdue".equals(type) && (chatId.isEmpty() || appId.isEmpty() || appSecret.isEmpty())) {
            throw new IllegalStateException("未配置飞书群或应用凭据");
        }
    }

    public void sendWebhook(List<Map<String, String>> employees) {
        ensureConfigured("daily");
        // The entire request body is [{"employeeName":"..."}]; no envelope or extra fields.
        JsonNode response = post(webhook, employees, null, "工作流 webhook", true);
        if (response != null) {
            JsonNode code = response.has("code") ? response.get("code") : response.get("StatusCode");
            if (code != null && code.asInt(-1) != 0) throw new DeliveryException("工作流拒绝请求，错误码 " + code.asInt(-1), false);
            if (response.has("success") && !response.path("success").asBoolean()) {
                throw new DeliveryException("工作流返回发送失败", false);
            }
        }
    }

    public synchronized String sendCard(Map<String, Object> card, String requestKey, int page) {
        ensureConfigured("overdue");
        String content;
        try { content = mapper.writeValueAsString(card); }
        catch (Exception e) { throw new DeliveryException("群消息卡片生成失败", false); }
        if (content.getBytes(StandardCharsets.UTF_8).length > 28_000) {
            throw new DeliveryException("单张消息卡片过大，未发送该页", false);
        }
        String accessToken = getToken();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("receive_id", chatId);
        body.put("msg_type", "interactive");
        body.put("content", content);
        body.put("uuid", UUID.nameUUIDFromBytes((requestKey + ":" + page).getBytes(StandardCharsets.UTF_8)).toString());
        long delay = nextMessageAt - System.currentTimeMillis();
        if (delay > 0) {
            try { Thread.sleep(delay); }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new DeliveryException("群消息发送已中断，尚未发送当前页", false);
            }
        }
        nextMessageAt = System.currentTimeMillis() + 250;
        JsonNode response = post(baseUrl + "/im/v1/messages?receive_id_type=chat_id", body, accessToken, "飞书群消息", true);
        requireSuccess(response, "飞书群消息");
        String id = response.path("data").path("message_id").asText("");
        if (id.isEmpty()) throw new DeliveryException("飞书未返回消息 ID，发送结果待确认", true);
        return id;
    }

    private String getToken() {
        if (token != null && System.currentTimeMillis() < tokenExpiresAt) return token;
        JsonNode response = post(baseUrl + "/auth/v3/tenant_access_token/internal",
                new Credentials(appId, appSecret), null, "飞书应用认证", false);
        requireSuccess(response, "飞书应用认证");
        token = response.path("tenant_access_token").asText("");
        if (token.isEmpty()) throw new DeliveryException("飞书未返回访问令牌", false);
        tokenExpiresAt = System.currentTimeMillis() + Math.max(0, response.path("expire").asLong(7200) - 120) * 1000L;
        return token;
    }

    private JsonNode post(String url, Object payload, String bearer, String action, boolean delivery) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (bearer != null) headers.setBearerAuth(bearer);
        try {
            ResponseEntity<String> response = http.postForEntity(URI.create(url), new HttpEntity<>(payload, headers), String.class);
            if (!response.getStatusCode().is2xxSuccessful()) throw new DeliveryException(action + "返回非成功状态", delivery);
            String body = response.getBody();
            if (body == null || body.trim().isEmpty()) return null;
            try { return mapper.readTree(body); }
            catch (Exception invalidJson) { throw new DeliveryException(action + "响应无法解析，发送结果待确认", delivery); }
        } catch (RestClientResponseException e) {
            throw new DeliveryException(action + "失败（HTTP " + e.getRawStatusCode() + "）",
                    delivery && e.getRawStatusCode() >= 500);
        } catch (RestClientException e) {
            // No automatic retry: a timeout does not prove that the receiver did not process the request.
            throw new DeliveryException(action + "连接失败或超时，请先核对接收结果", delivery);
        }
    }

    private void requireSuccess(JsonNode response, String action) {
        if (response == null || !response.has("code")) throw new DeliveryException(action + "响应缺少结果码", true);
        if (response.path("code").asInt(-1) != 0) {
            throw new DeliveryException(action + "失败（错误码 " + response.path("code").asInt(-1) + "），请检查应用权限和机器人是否在群内", false);
        }
    }

    private static class Credentials {
        public final String app_id;
        public final String app_secret;
        Credentials(String id, String secret) { app_id = id; app_secret = secret; }
        @Override public String toString() { return "Feishu credentials [redacted]"; }
    }

    public static class DeliveryException extends IllegalStateException {
        public final boolean uncertain;
        public DeliveryException(String message, boolean uncertain) { super(message); this.uncertain = uncertain; }
    }
}
