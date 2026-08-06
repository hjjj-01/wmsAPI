package org.example.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service

public class FeiShuPushService {
    @Value("${feishu.webhookFL}")
    private String webhookFL;
    @Value("${feishu.webhookStockTake}")
    private String webhookStockTake;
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
            String response = restTemplate.postForObject(webhookFL, body, String.class);
            System.out.println("飞书推送返回: " + response);
        } catch (Exception e) {
            System.err.println("推送失败: " + e.getMessage());
        }
    }
    public void sendToBitable(String flAllName, BigDecimal realNumber,String remark) {
        // 直接发字段，不要 msg_type / content 包装
        Map<String, Object> body = new HashMap<>();
        body.put("flAllName", flAllName);
        body.put("realNumber", realNumber);
        body.put("remark",remark);

        try {
            String response = restTemplate.postForObject(
                    webhookStockTake,   // 注意：这是多维表格的 webhook 地址，不是机器人的
                    body,
                    String.class
            );
            System.out.println("多维表格返回: " + response);
        } catch (Exception e) {
            System.err.println("写入失败: " + e.getMessage());
        }
    }


}
