package org.example.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.repository.AccessoriesRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class FlDailyShippingNotifyService {
    private static final Logger logger = LoggerFactory.getLogger(FlDailyShippingNotifyService.class);
    private static final String TOKEN_URL = "https://open.feishu.cn/open-apis/auth/v3/tenant_access_token/internal";
    private static final String MESSAGE_URL = "https://open.feishu.cn/open-apis/im/v1/messages?receive_id_type=chat_id";

    private final AccessoriesRepository accessoriesRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final String appId;
    private final String appSecret;
    private final String chatId;

    public FlDailyShippingNotifyService(
            AccessoriesRepository accessoriesRepository,
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${feishu.fl-daily-shipping.enabled:true}") boolean enabled,
            @Value("${feishu.fl-daily-shipping.app-id:}") String appId,
            @Value("${feishu.fl-daily-shipping.app-secret:}") String appSecret,
            @Value("${feishu.fl-daily-shipping.chat-id:}") String chatId) {
        this.accessoriesRepository = accessoriesRepository;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.appId = trim(appId);
        this.appSecret = trim(appSecret);
        this.chatId = trim(chatId);
    }

    public int pushDailyUnfinishedShippingOrders(){
        if(!enabled){
            logger.info("辅料未完成发货每日推送已关闭");
            return 0;
        }
        if(appId.isEmpty() || appSecret.isEmpty() || chatId.isEmpty()){
            logger.warn("辅料未完成发货每日推送未执行：请配置 app-id、app-secret 和 chat-id");
            return 0;
        }

        List<Map<String, Object>> orders = accessoriesRepository.getUnfinishedShippingOrdersForDailyPush();
        String tenantAccessToken = getTenantAccessToken();
        sendCard(tenantAccessToken, buildCard(orders));
        return 1;
    }

    private String getTenantAccessToken(){
        Map<String, String> body = new HashMap<>();
        body.put("app_id", appId);
        body.put("app_secret", appSecret);
        Map<?, ?> response = restTemplate.postForObject(TOKEN_URL, body, Map.class);
        ensureFeishuSuccess(response, "获取 tenant_access_token");
        Object token = response == null ? null : response.get("tenant_access_token");
        if(token == null || trim(String.valueOf(token)).isEmpty()){
            throw new RuntimeException("飞书未返回 tenant_access_token");
        }
        return String.valueOf(token);
    }

    private void sendCard(String tenantAccessToken, Map<String, Object> card){
        Map<String, Object> body = new HashMap<>();
        body.put("receive_id", chatId);
        body.put("msg_type", "interactive");
        try {
            body.put("content", objectMapper.writeValueAsString(card));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("飞书卡片序列化失败", e);
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(tenantAccessToken);
        ResponseEntity<Map> response = restTemplate.postForEntity(
                MESSAGE_URL,
                new HttpEntity<>(body, headers),
                Map.class);
        ensureFeishuSuccess(response.getBody(), "发送未完成发货明细");
    }

    private Map<String, Object> buildCard(List<Map<String, Object>> orders){
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        int todayNewUnshippedCount = 0;
        int healthyCount = 0;
        int warningCount = 0;
        int overdueCount = 0;
        int expeditedCount = 0;
        int partiallyShippedCount = 0;
        int partiallyShippedOverThirtyDaysCount = 0;
        int missingAgingTimeCount = 0;
        int shortageUnshippedCount = 0;
        int todayNewShortageCount = 0;
        int[] statusCounts = new int[6];
        for(Map<String, Object> order : orders){
            boolean createdToday = timingValue(order).startsWith(today);
            boolean shortage = isShortage(order);
            int status = intValue(order, "complete");
            if(status >= 1 && status <= 5){
                statusCounts[status]++;
            }
            if(createdToday){
                todayNewUnshippedCount++;
            }
            if(shortage){
                shortageUnshippedCount++;
                if(createdToday){
                    todayNewShortageCount++;
                }
            }
            if(status == 5){
                partiallyShippedCount++;
                if(value(order, "partialShippingTime").isEmpty()){
                    missingAgingTimeCount++;
                }else if(intValue(order, "ageDays") > 30){
                    partiallyShippedOverThirtyDaysCount++;
                }
                continue;
            }
            if(intValue(order, "isUrgent") == 1){
                expeditedCount++;
                continue;
            }
            if(timingValue(order).isEmpty()){
                missingAgingTimeCount++;
                continue;
            }
            int ageDays = intValue(order, "ageDays");
            if(ageDays > 8){
                overdueCount++;
            }else if(ageDays >= 6){
                warningCount++;
            }else{
                healthyCount++;
            }
        }

        orders.sort((left, right) -> {
            int priorityCompare = Integer.compare(priority(left), priority(right));
            if(priorityCompare != 0){
                return priorityCompare;
            }
            int ageCompare = Integer.compare(intValue(right, "ageDays"), intValue(left, "ageDays"));
            if(ageCompare != 0){
                return ageCompare;
            }
            return value(left, "sourceNo").compareTo(value(right, "sourceNo"));
        });

        Map<String, Object> card = new LinkedHashMap<>();
        Map<String, Object> config = new HashMap<>();
        config.put("wide_screen_mode", true);
        card.put("config", config);

        Map<String, Object> header = new LinkedHashMap<>();
        header.put("template", overdueCount > 0 || expeditedCount > 0 || partiallyShippedOverThirtyDaysCount > 0
                ? "red"
                : warningCount > 0 || shortageUnshippedCount > 0 || partiallyShippedCount > 0 ? "orange" : "blue");
        Map<String, String> title = new HashMap<>();
        title.put("tag", "plain_text");
        title.put("content", "辅料未完成发货日报 · " + orders.size() + "单");
        header.put("title", title);
        card.put("header", header);

        List<Map<String, Object>> elements = new ArrayList<>();
        elements.add(markdown("截至 **" + today + "**\n"
                + "\n**今日情况**\n"
                + "今日新增未发 **" + todayNewUnshippedCount + "** 单  ｜  今日新单中缺料 **" + todayNewShortageCount + "** 单\n"
                + "\n**未完成订单：" + orders.size() + " 单**\n"
                + "待配货 **" + statusCounts[1] + "**  ｜  配货中 **" + statusCounts[2]
                + "**  ｜  部分配货完成 **" + statusCounts[3] + "**\n"
                + "全部配货完成 **" + statusCounts[4] + "**  ｜  部分发货 **" + statusCounts[5] + "**\n"
                + "\n**时效与风险**\n"
                + "健康 1–5天 **" + healthyCount + "**  ｜  预警 6–8天 **" + warningCount
                + "**  ｜  超期 >8天 **" + overdueCount + "**\n"
                + "加急 **" + expeditedCount + "**  ｜  缺料 **" + shortageUnshippedCount
                + "**  ｜  部分发货待闭环 **" + partiallyShippedCount + "**\n"
                + "部分发货超30天 **" + partiallyShippedOverThirtyDaysCount + "**"
                + (missingAgingTimeCount > 0 ? "\n未记录计时起点 **" + missingAgingTimeCount + "** 单" : "")));

        if(!orders.isEmpty()){
            elements.add(buildDetailsPanel(orders));
        }
        card.put("elements", elements);
        return card;
    }

    private Map<String, Object> buildDetailsPanel(List<Map<String, Object>> orders){
        Map<String, Object> panel = new LinkedHashMap<>();
        panel.put("tag", "collapsible_panel");
        panel.put("expanded", false);
        panel.put("background_color", "grey");

        Map<String, Object> border = new HashMap<>();
        border.put("color", "grey");
        border.put("corner_radius", "5px");
        panel.put("border", border);

        Map<String, Object> panelHeader = new LinkedHashMap<>();
        Map<String, String> panelTitle = new HashMap<>();
        panelTitle.put("tag", "plain_text");
        panelTitle.put("content", "查看全部 " + orders.size() + " 条订单明细（按处理优先级排序）");
        panelHeader.put("title", panelTitle);
        panelHeader.put("background_color", "grey");
        panelHeader.put("vertical_align", "center");
        panelHeader.put("padding", "8px 8px 8px 8px");
        panelHeader.put("position", "top");
        panel.put("header", panelHeader);

        List<Map<String, Object>> detailElements = new ArrayList<>();
        StringBuilder details = new StringBuilder();
        for(int i = 0; i < orders.size(); i++){
            Map<String, Object> order = orders.get(i);
            details.append(i + 1).append(". **").append(value(order, "sourceNo")).append("**")
                    .append("  |  ").append(agingText(order))
                    .append("  |  ").append(statusText(intValue(order, "complete"))).append("\n")
                    .append("时效开始：").append(orDash(value(order, "planOrderDate")));
            if(intValue(order, "complete") == 5){
                details.append("  |  部分发货：").append(orDash(value(order, "partialShippingTime")));
            }
            details.append("\n")
                    .append("工厂：").append(orDash(value(order, "factory")))
                    .append("  |  款号：").append(orDash(value(order, "targetStyle")));
            String unexpectedSituation = value(order, "unexpectedSituation");
            if(!unexpectedSituation.isEmpty()){
                details.append("\n特殊情况：").append(unexpectedSituation);
            }
            details.append("\n\n");
            if((i + 1) % 20 == 0 || i == orders.size() - 1){
                detailElements.add(markdown(details.toString().trim()));
                details.setLength(0);
            }
        }
        panel.put("elements", detailElements);
        return panel;
    }

    private Map<String, Object> markdown(String content){
        Map<String, Object> element = new HashMap<>();
        element.put("tag", "div");
        Map<String, String> text = new HashMap<>();
        text.put("tag", "lark_md");
        text.put("content", content);
        element.put("text", text);
        return element;
    }

    private void ensureFeishuSuccess(Map<?, ?> response, String action){
        Object code = response == null ? null : response.get("code");
        if(!(code instanceof Number) || ((Number) code).intValue() != 0){
            Object message = response == null ? null : response.get("msg");
            throw new RuntimeException(action + "失败：" + (message == null ? "飞书返回异常" : message));
        }
    }

    private String agingText(Map<String, Object> order){
        if(intValue(order, "complete") == 5){
            if(value(order, "partialShippingTime").isEmpty()){
                return "部分发货 · 未记录时间";
            }
            int days = intValue(order, "ageDays");
            return "部分发货后 " + days + "天" + (days > 30 ? "（超30天）" : "");
        }
        String timingStart = timingValue(order);
        if(timingStart.isEmpty()){
            return "未设置时效开始时间";
        }
        int days = intValue(order, "ageDays");
        if(intValue(order, "isUrgent") == 1){
            return "加急 · " + (value(order, "planOrderDate").isEmpty() ? "创建后 " : "时效开始后 ") + days + "天";
        }
        String level = days > 8 ? "超期" : days >= 6 ? "预警" : "健康";
        return level + " " + days + "天";
    }

    private int priority(Map<String, Object> order){
        if(intValue(order, "complete") != 5 && intValue(order, "isUrgent") == 1){
            return 0;
        }
        if(intValue(order, "complete") != 5 && intValue(order, "ageDays") > 8){
            return 1;
        }
        if(intValue(order, "complete") == 5 && intValue(order, "ageDays") > 30){
            return 1;
        }
        if(intValue(order, "complete") == 5){
            return 2;
        }
        if(isShortage(order)){
            return 3;
        }
        if(intValue(order, "ageDays") >= 6){
            return 4;
        }
        return 5;
    }

    private boolean isShortage(Map<String, Object> order){
        return value(order, "unexpectedSituation").startsWith("缺料");
    }

    private String statusText(int status){
        switch (status){
            case 1: return "待配货";
            case 2: return "配货中";
            case 3: return "部分配货完成";
            case 4: return "全部配货完成";
            case 5: return "部分发货";
            default: return "未知状态";
        }
    }

    private int intValue(Map<String, Object> values, String key){
        Object value = mapValue(values, key);
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private String value(Map<String, Object> values, String key){
        Object value = mapValue(values, key);
        return value == null ? "" : clean(String.valueOf(value));
    }

    private Object mapValue(Map<String, Object> values, String key){
        Object value = values.get(key);
        if(value == null){
            value = values.get(key.toUpperCase(Locale.ROOT));
        }
        return value;
    }

    private String clean(String value){
        return trim(value).replace("\r", " ").replace("\n", " ");
    }

    private String orDash(String value){
        return value.isEmpty() ? "-" : value;
    }

    private String timingValue(Map<String, Object> order){
        String plan = value(order, "planOrderDate");
        return plan.isEmpty() ? value(order, "createTime") : plan;
    }

    private static String trim(String value){
        return value == null ? "" : value.trim();
    }
}
