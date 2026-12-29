package org.example.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lasenyun OMS authentication. The access token is kept in the backend so
 * later OMS business calls do not need credentials or token handling in Vue.
 */
@Service
public class LasenyunOmsAuthService {
    private static final long TOKEN_SAFETY_WINDOW_MILLIS = 60_000L;
    private static final long DEFAULT_TOKEN_LIFETIME_MILLIS = 30 * 60 * 1000L;

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String tenantName;
    private final String username;
    private final String password;
    private final boolean rememberMe;

    private volatile TokenSnapshot tokenSnapshot;

    public LasenyunOmsAuthService(
            RestTemplate restTemplate,
            @Value("${lasenyun.oms.base-url:https://www.lasenyun.com}") String baseUrl,
            @Value("${lasenyun.oms.tenant-name:}") String tenantName,
            @Value("${lasenyun.oms.username:}") String username,
            @Value("${lasenyun.oms.password:}") String password,
            @Value("${lasenyun.oms.remember-me:false}") boolean rememberMe) {
        this.restTemplate = restTemplate;
        this.baseUrl = trim(baseUrl).replaceAll("/+$", "");
        this.tenantName = trim(tenantName);
        this.username = trim(username);
        this.password = password == null ? "" : password;
        this.rememberMe = rememberMe;
    }

    /**
     * Login to OMS and return the token data received from the upstream API.
     * A successful response is cached for later OMS calls.
     */
    public synchronized Map<String, Object> login() {
        ensureCredentials();

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("tenantName", tenantName);
        requestBody.put("username", username);
        requestBody.put("password", password);
        requestBody.put("rememberMe", rememberMe);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<Map> response;
        try {
            response = restTemplate.exchange(
                    baseUrl + "/admin-api/system/auth/login",
                    HttpMethod.POST,
                    new HttpEntity<>(requestBody, headers),
                    Map.class);
        } catch (RestClientException e) {
            throw new IllegalStateException("Lasenyun OMS 登录请求失败", e);
        }

        Map<?, ?> body = response.getBody();
        int code = numberValue(body == null ? null : body.get("code"));
        if (code != 0) {
            String message = body == null ? "上游未返回响应" : trim(String.valueOf(body.get("msg")));
            throw new IllegalStateException("Lasenyun OMS 登录失败" + (message.isEmpty() ? "" : "：" + message));
        }

        Map<?, ?> data = body == null || !(body.get("data") instanceof Map)
                ? null : (Map<?, ?>) body.get("data");
        String accessToken = textValue(data, "accessToken");
        if (accessToken.isEmpty()) {
            throw new IllegalStateException("Lasenyun OMS 登录响应缺少 accessToken");
        }

        long expiresTime = longValue(data, "expiresTime");
        if (expiresTime <= 0) {
            expiresTime = System.currentTimeMillis() + DEFAULT_TOKEN_LIFETIME_MILLIS;
        }
        tokenSnapshot = new TokenSnapshot(accessToken, expiresTime);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", value(data, "userId"));
        result.put("accessToken", accessToken);
        result.put("refreshToken", value(data, "refreshToken"));
        result.put("expiresTime", expiresTime);
        return result;
    }

    /** Return a usable cached token, logging in once when absent or expired. */
    public String getAccessToken() {
        TokenSnapshot cached = tokenSnapshot;
        if (cached != null && cached.isUsable()) {
            return cached.accessToken;
        }
        return String.valueOf(login().get("accessToken"));
    }

    private void ensureCredentials() {
        if (username.isEmpty() || password.isEmpty()) {
            throw new IllegalStateException("请在后端配置 lasenyun.oms.username 和 lasenyun.oms.password");
        }
    }

    private static String textValue(Map<?, ?> values, String key) {
        return values == null ? "" : trim(values.get(key));
    }

    private static String value(Map<?, ?> values, String key) {
        Object value = values == null ? null : values.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private static int numberValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(trim(value));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static long longValue(Map<?, ?> values, String key) {
        Object value = values == null ? null : values.get(key);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(trim(value));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private static String trim(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static final class TokenSnapshot {
        private final String accessToken;
        private final long expiresTime;

        private TokenSnapshot(String accessToken, long expiresTime) {
            this.accessToken = accessToken;
            this.expiresTime = expiresTime;
        }

        private boolean isUsable() {
            return !accessToken.isEmpty()
                    && System.currentTimeMillis() + TOKEN_SAFETY_WINDOW_MILLIS < expiresTime;
        }
    }
}
