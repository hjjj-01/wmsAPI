package org.example.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service

public class FeiShuPushService {
    @Value("${feishu.webhookFL}")
    private String webhook;
    private final RestTemplate restTemplate = new RestTemplate();

    public void sendFlNoToZT(String content) {
        // 飞书格式: {"msg_type":"text","content":{"text":"内容"}}
        Map<String, Object> body = new HashMap<>();
        body.put("msg_type", "text");

        Map<String, String> contentMap = new HashMap<>();
        contentMap.put("text", content); // 这里的 key 必须是 text
        body.put("content", contentMap);

        // 2. 发送请求
        try {
            String response = restTemplate.postForObject(webhook, body, String.class);
            System.out.println("飞书推送返回: " + response);
        } catch (Exception e) {
            System.err.println("推送失败: " + e.getMessage());
        }
    }

}
