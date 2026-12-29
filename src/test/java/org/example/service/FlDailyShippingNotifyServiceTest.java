package org.example.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FlDailyShippingNotifyServiceTest {

    @Test
    void missingConfigurationSkipsWithoutQueryingOrders(){
        AccessoriesRepository repository = mock(AccessoriesRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        FlDailyShippingNotifyService service = new FlDailyShippingNotifyService(
                repository, restTemplate, new ObjectMapper(), true, "", "", "");

        assertEquals(0, service.pushDailyUnfinishedShippingOrders());

        verify(repository, never()).getUnfinishedShippingOrdersForDailyPush();
    }

    @Test
    void configuredPushSendsOneCollapsedCardWithAllOrdersAndSummary() throws Exception {
        AccessoriesRepository repository = mock(AccessoriesRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ObjectMapper objectMapper = new ObjectMapper();
        FlDailyShippingNotifyService service = new FlDailyShippingNotifyService(
                repository, restTemplate, objectMapper, true,
                "app-id", "app-secret", "chat-id");

        List<Map<String, Object>> orders = new ArrayList<>();
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        for(int i = 1; i <= 31; i++){
            Map<String, Object> order = new HashMap<>();
            order.put("sourceNo", "FX260929-" + String.format("%04d", i));
            order.put("createTime", (i <= 5 ? today : "2026-09-20") + " 09:00:00");
            order.put("ageDays", i == 31 ? 31 : i <= 9 ? 10 : i <= 20 ? 7 : 5);
            order.put("complete", i <= 3 ? i : i == 31 ? 5 : 4);
            if(i == 2){
                order.put("isUrgent", 1);
            }
            if(i == 31){
                order.put("partialShippingTime", "2026-10-03 09:00:00");
            }
            if(i <= 3){
                order.put("unexpectedSituation", "缺料");
            }else if(i <= 6){
                order.put("unexpectedSituation", "缺料（处理方案：等待到货）");
            }
            orders.add(order);
        }
        when(repository.getUnfinishedShippingOrdersForDailyPush()).thenReturn(orders);

        Map<String, Object> tokenResponse = new HashMap<>();
        tokenResponse.put("code", 0);
        tokenResponse.put("tenant_access_token", "token");
        when(restTemplate.postForObject(
                eq("https://open.feishu.cn/open-apis/auth/v3/tenant_access_token/internal"),
                anyMap(),
                eq(Map.class))).thenReturn(tokenResponse);

        Map<String, Object> sendResponse = new HashMap<>();
        sendResponse.put("code", 0);
        when(restTemplate.postForEntity(
                eq("https://open.feishu.cn/open-apis/im/v1/messages?receive_id_type=chat_id"),
                any(HttpEntity.class),
                eq(Map.class))).thenReturn(ResponseEntity.ok(sendResponse));

        assertEquals(1, service.pushDailyUnfinishedShippingOrders());

        ArgumentCaptor<HttpEntity> messageCaptor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate, times(1)).postForEntity(
                eq("https://open.feishu.cn/open-apis/im/v1/messages?receive_id_type=chat_id"),
                messageCaptor.capture(),
                eq(Map.class));

        Map<?, ?> messageBody = (Map<?, ?>) messageCaptor.getValue().getBody();
        Map<?, ?> card = objectMapper.readValue(String.valueOf(messageBody.get("content")), Map.class);
        List<?> elements = (List<?>) card.get("elements");

        Map<?, ?> summary = (Map<?, ?>) elements.get(0);
        Map<?, ?> summaryText = (Map<?, ?>) summary.get("text");
        String summaryContent = String.valueOf(summaryText.get("content"));
        assertTrue(summaryContent.contains("今日新增未发 **5** 单"));
        assertTrue(summaryContent.contains("今日新单中缺料 **5** 单"));
        assertTrue(summaryContent.contains("待配货 **1**"));
        assertTrue(summaryContent.contains("配货中 **1**"));
        assertTrue(summaryContent.contains("部分配货完成 **1**"));
        assertTrue(summaryContent.contains("全部配货完成 **27**"));
        assertTrue(summaryContent.contains("部分发货 **1**"));
        assertTrue(summaryContent.contains("健康 1–5天 **10**"));
        assertTrue(summaryContent.contains("预警 6–8天 **11**"));
        assertTrue(summaryContent.contains("超期 >8天 **8**"));
        assertTrue(summaryContent.contains("加急 **1**"));
        assertTrue(summaryContent.contains("缺料 **6**"));
        assertTrue(summaryContent.contains("部分发货待闭环 **1**"));
        assertTrue(summaryContent.contains("部分发货超30天 **1**"));

        Map<?, ?> panel = (Map<?, ?>) elements.get(1);
        assertEquals("collapsible_panel", panel.get("tag"));
        assertFalse((Boolean) panel.get("expanded"));
        List<?> detailElements = (List<?>) panel.get("elements");
        assertEquals(2, detailElements.size());
        String firstDetails = String.valueOf(((Map<?, ?>) ((Map<?, ?>) detailElements.get(0)).get("text")).get("content"));
        String lastDetails = String.valueOf(((Map<?, ?>) ((Map<?, ?>) detailElements.get(1)).get("text")).get("content"));
        String allDetails = firstDetails + "\n" + lastDetails;
        assertTrue(firstDetails.contains("FX260929-0002"));
        assertTrue(firstDetails.contains("加急 · 创建后 10天"));
        assertTrue(allDetails.contains("超期 10天"));
        assertTrue(allDetails.contains("预警 7天"));
        assertTrue(allDetails.contains("特殊情况：缺料"));
        assertTrue(allDetails.contains("FX260929-0031"));
        assertTrue(allDetails.contains("部分发货后 31天（超30天）"));
    }
}
