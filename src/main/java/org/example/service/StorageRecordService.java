package org.example.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.StorageRecord;
import org.example.repository.StorageRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class StorageRecordService {

    @Autowired
    private StorageRecordRepository storageRecordRepository;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;   // 用于解析JSON

    @Value("${wms.login.username}")
    private String username;

    @Value("${wms.login.password}")
    private String password;

    @Value("${wms.login.tenantId}")
    private String tenantId;

    private static final String LOGIN_URL = "https://wms.lasenyun.com/admin-api/system/auth/login";
    private static final String SELECT_URL_TEMPLATE = "https://wms.lasenyun.com/admin-api/wms/order-delivery-picking/page?pageNo=1&pageSize=100&pickingNo={pickingNo}&waveNo=&deliveryOrderCode=&remark=";
    private static final String TOKEN_CACHE_KEY = "wms_token";

    /**
     * 根据拣货单号获取第一个来源单号
     * @param storageRecord 包含拣货单号的对象
     * @return 来源单号，若未找到则返回 null
     */
    public String getOriginOrder(StorageRecord storageRecord) {
        // 1. 获取有效token
        String token = getValidToken();
        if (token == null) {
            System.err.println("无法获取有效token，请求中止");
            return null;
        }

        // 2. 构建请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + token);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        // 3. 发送查询请求
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    SELECT_URL_TEMPLATE,
                    HttpMethod.GET,
                    entity,
                    String.class,
                    storageRecord.getPickingNo()
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                String jsonResponse = response.getBody();
                // 解析提取 deliveryOrderCodeList[0]
                return extractFirstDeliveryOrderCode(jsonResponse);
            } else {
                if (response.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                    redisTemplate.delete(TOKEN_CACHE_KEY);
                    return retryWithNewToken(storageRecord);
                }
                System.err.println("请求失败，状态码: " + response.getStatusCode());
                return null;
            }
        } catch (RestClientException e) {
            System.err.println("请求外部接口异常: " + e.getMessage());
            return null;
        }
    }

    /**
     * token失效时，清除缓存并重试
     */
    private String retryWithNewToken(StorageRecord storageRecord) {
        String token = getValidToken();
        if (token == null) {
            return null;
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + token);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    SELECT_URL_TEMPLATE,
                    HttpMethod.GET,
                    entity,
                    String.class,
                    storageRecord.getPickingNo()
            );
            if (response.getStatusCode().is2xxSuccessful()) {
                return extractFirstDeliveryOrderCode(response.getBody());
            }
        } catch (RestClientException e) {
            System.err.println("重试请求仍然失败: " + e.getMessage());
        }
        return null;
    }

    /**
     * 从响应JSON中提取 data.list[0].deliveryOrderCodeList[0]
     */
    private String extractFirstDeliveryOrderCode(String jsonResponse) {
        try {
            JsonNode root = objectMapper.readTree(jsonResponse);
            // 检查 code 是否等于 0
            if (!root.has("code") || root.get("code").asInt() != 0) {
                System.err.println("接口返回 code 非0，响应: " + jsonResponse);
                return null;
            }
            JsonNode data = root.get("data");
            if (data == null || !data.has("list")) {
                System.err.println("响应中缺少 data.list");
                return null;
            }
            JsonNode list = data.get("list");
            if (!list.isArray() || list.size() == 0) {
                System.err.println("data.list 为空数组");
                return null;
            }
            JsonNode firstItem = list.get(0);
            if (firstItem == null || !firstItem.has("deliveryOrderCodeList")) {
                System.err.println("第一个元素中缺少 deliveryOrderCodeList");
                return null;
            }
            JsonNode codeList = firstItem.get("deliveryOrderCodeList");
            if (!codeList.isArray() || codeList.size() == 0) {
                System.err.println("deliveryOrderCodeList 为空");
                return null;
            }
            return codeList.get(0).asText();
        } catch (Exception e) {
            System.err.println("解析JSON提取来源单号异常: " + e.getMessage());
            return null;
        }
    }

    /**
     * 从Redis获取有效token，若不存在则调用登录接口
     */
    public String getValidToken() {
        String token = redisTemplate.opsForValue().get(TOKEN_CACHE_KEY);
        if (token != null && !token.isEmpty()) {
            return token;
        }

        synchronized (this) {
            token = redisTemplate.opsForValue().get(TOKEN_CACHE_KEY);
            if (token != null) {
                return token;
            }
            return loginAndCacheToken();
        }
    }

    /**
     * 调用登录接口获取token并存入Redis（缓存24小时）
     */
    private String loginAndCacheToken() {
        Map<String, Object> loginBody = new HashMap<>();
        loginBody.put("username", username);
        loginBody.put("password", password);
        loginBody.put("rememberMe", true);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("tenant-id", tenantId);

        HttpEntity<Map<String, Object>> loginEntity = new HttpEntity<>(loginBody, headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(
                    LOGIN_URL,
                    HttpMethod.POST,
                    loginEntity,
                    Map.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                Object codeObj = body.get("code");

                if (codeObj != null && codeObj.equals(0)) {
                    Map<String, Object> data = (Map<String, Object>) body.get("data");
                    if (data != null && data.containsKey("accessToken")) {
                        String accessToken = data.get("accessToken").toString();
                        redisTemplate.opsForValue().set(TOKEN_CACHE_KEY, accessToken, 24, TimeUnit.HOURS);
                        return accessToken;
                    } else {
                        System.err.println("登录响应data中未找到accessToken字段，完整data: " + data);
                        return null;
                    }
                } else {
                    System.err.println("登录失败，code=" + codeObj + ", msg=" + body.get("msg"));
                    return null;
                }
            } else {
                System.err.println("登录HTTP请求失败，状态码: " + response.getStatusCode());
                return null;
            }
        } catch (RestClientException e) {
            System.err.println("登录请求异常: " + e.getMessage());
            return null;
        }
    }

    public boolean storageRecordSave(StorageRecord storageRecord) {
        return storageRecordRepository.storageRecordSave(storageRecord);
    }

    public List<StorageRecord> storageRecordList(StorageRecord storageRecord){
        int offset  = (storageRecord.getPageNum() - 1) * storageRecord.getPageSize();
        return storageRecordRepository.storageRecordList(storageRecord,offset);
    }

    public boolean storageMoveSave(StorageRecord storageRecord){
        return storageRecordRepository.storageMoveSave(storageRecord);
    }
}