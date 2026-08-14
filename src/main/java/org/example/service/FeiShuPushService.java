package org.example.service;

import org.example.model.Accessories;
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
    @Value("${feishu.webhookFullInspectionHandover}")
    private String webhookFullInspectionHandover;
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
//    辅料到货推送
    public void sendAccessoriesAwaitCode(String flName, String flColor, String flType, List<Accessories> accessories,BigDecimal storageNumber) {
        // 1. 拼接生产单明细
        StringBuilder detail = new StringBuilder();
        if (accessories == null || accessories.isEmpty()) {
            detail.append("暂无等待该辅料的生产单");
        } else {
            for (Accessories acc : accessories) {
                detail.append("- ").append(acc.getCreateTime())
                        .append(" | ").append(acc.getStorageCode()).append(" 待发数量：")
                        .append(acc.getStockNumber()).append("\n");
            }
        }

        // 2. 构建卡片
        Map<String, Object> card = new HashMap<>();

        // 2.1 宽屏配置
        Map<String, Object> config = new HashMap<>();
        config.put("wide_screen_mode", true);
        card.put("config", config);

        // 2.2 标题栏（真正的标题）
        Map<String, Object> header = new HashMap<>();
        Map<String, String> headerTitle = new HashMap<>();
        headerTitle.put("tag", "plain_text");
        headerTitle.put("content", "【到货提醒】");
        header.put("title", headerTitle);
        header.put("template", "blue"); // 颜色主题: blue/green/orange/red/grey
        card.put("header", header);

        // 2.3 正文内容
        List<Object> elements = new ArrayList<>();

        Map<String, Object> titleElem = new HashMap<>();
        titleElem.put("tag", "div");
        Map<String, String> titleText = new HashMap<>();
        titleText.put("tag", "lark_md");
        titleText.put("content", "本次入库 [" + flName + flColor + flType + "] 共： " + storageNumber + "件 ，以下是等待该辅料的生产单：");
        titleElem.put("text", titleText);
        elements.add(titleElem);

        Map<String, Object> detailElem = new HashMap<>();
        detailElem.put("tag", "div");
        Map<String, String> detailText = new HashMap<>();
        detailText.put("tag", "lark_md");
        detailText.put("content", detail.toString());
        detailElem.put("text", detailText);
        elements.add(detailElem);

        card.put("elements", elements);

        // 3. 构建请求体
        Map<String, Object> body = new HashMap<>();
        body.put("msg_type", "interactive");
        body.put("card", card);

        // 4. 发送请求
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

    /**
     * 全检交接环节登记飞书推送（卡片消息）
     */
    public void sendFullInspectionHandoverNotify(String stageName, String stageColor,
                                          String handoverNo, String location,
                                          String operator, String time,
                                          List<Map<String, Object>> items) {
        // 入库单明细文本
        StringBuilder itemsText = new StringBuilder();
        for (Map<String, Object> item : items) {
            String storageNo = (String) item.getOrDefault("storage_no", "-");
            Object pieceCount = item.getOrDefault("piece_count", "-");
            String styleNo = (String) item.getOrDefault("style_no", "-");
            itemsText.append("入库单：").append(storageNo)
                     .append("  |  件数：").append(pieceCount)
                     .append("  |  款号：").append(styleNo != null ? styleNo : "-")
                     .append("\n");
        }

        Map<String, Object> card = new HashMap<>();
        // header
        Map<String, Object> header = new HashMap<>();
        header.put("template", stageColor);
        Map<String, Object> title = new HashMap<>();
        title.put("tag", "plain_text");
        title.put("content", stageName + "登记通知");
        header.put("title", title);
        card.put("header", header);

        // elements
        List<Map<String, Object>> elements = new ArrayList<>();

        // 第一行：交接单号 + 登记位置
        Map<String, Object> div1 = new HashMap<>();
        div1.put("tag", "div");
        List<Map<String, Object>> fields1 = new ArrayList<>();
        Map<String, Object> f1 = new HashMap<>();
        f1.put("is_short", true);
        Map<String, Object> f1text = new HashMap<>();
        f1text.put("tag", "lark_md");
        f1text.put("content", "**交接单号**\n" + handoverNo);
        f1.put("text", f1text);
        fields1.add(f1);
        Map<String, Object> f2 = new HashMap<>();
        f2.put("is_short", true);
        Map<String, Object> f2text = new HashMap<>();
        f2text.put("tag", "lark_md");
        f2text.put("content", "**登记位置**\n" + (location != null && !location.isEmpty() ? location : "-"));
        f2.put("text", f2text);
        fields1.add(f2);
        div1.put("fields", fields1);
        elements.add(div1);

        // 第二行：登记时间 + 操作人
        Map<String, Object> div2 = new HashMap<>();
        div2.put("tag", "div");
        List<Map<String, Object>> fields2 = new ArrayList<>();
        Map<String, Object> f3 = new HashMap<>();
        f3.put("is_short", true);
        Map<String, Object> f3text = new HashMap<>();
        f3text.put("tag", "lark_md");
        f3text.put("content", "**登记时间**\n" + time);
        f3.put("text", f3text);
        fields2.add(f3);
        Map<String, Object> f4 = new HashMap<>();
        f4.put("is_short", true);
        Map<String, Object> f4text = new HashMap<>();
        f4text.put("tag", "lark_md");
        f4text.put("content", "**操作人**\n" + operator);
        f4.put("text", f4text);
        fields2.add(f4);
        div2.put("fields", fields2);
        elements.add(div2);

        // 分割线 + 入库单明细
        Map<String, Object> hr = new HashMap<>();
        hr.put("tag", "hr");
        elements.add(hr);

        Map<String, Object> div3 = new HashMap<>();
        div3.put("tag", "div");
        Map<String, Object> itemText = new HashMap<>();
        itemText.put("tag", "lark_md");
        itemText.put("content", "**入库单明细：**\n" + itemsText.toString().trim());
        div3.put("text", itemText);
        elements.add(div3);

        card.put("elements", elements);

        Map<String, Object> body = new HashMap<>();
        body.put("msg_type", "interactive");
        body.put("card", card);

        try {
            String response = restTemplate.postForObject(webhookFullInspectionHandover, body, String.class);
            System.out.println("全检交接飞书推送返回: " + response);
        } catch (Exception e) {
            System.err.println("全检交接飞书推送失败: " + e.getMessage());
        }
    }

    /**
     * 每日未完成交接单提醒（卡片消息）
     */
    public void sendDailyStuckReport(List<Map<String, Object>> stuckList) {
        if (stuckList == null || stuckList.isEmpty()) return;

        // 按类型分组统计
        int type1 = 0, type2 = 0, type3 = 0;
        StringBuilder itemsText = new StringBuilder();
        for (Map<String, Object> item : stuckList) {
            int type = (Integer) item.get("stuckType");
            if (type == 1) type1++;
            else if (type == 2) type2++;
            else if (type == 3) type3++;

            itemsText.append((String) item.get("handover_no"))
                     .append("  |  ")
                     .append((String) item.get("currentStage"))
                     .append("  →  ")
                     .append((String) item.get("nextStage"))
                     .append("\n");
        }

        Map<String, Object> card = new HashMap<>();

        // header
        Map<String, Object> header = new HashMap<>();
        header.put("template", "yellow");
        Map<String, Object> title = new HashMap<>();
        title.put("tag", "plain_text");
        title.put("content", "昨日未完成交接单提醒");
        header.put("title", title);
        card.put("header", header);

        List<Map<String, Object>> elements = new ArrayList<>();

        // 统计行
        Map<String, Object> divSummary = new HashMap<>();
        divSummary.put("tag", "div");
        Map<String, Object> summaryText = new HashMap<>();
        summaryText.put("tag", "lark_md");
        summaryText.put("content", "**统计：**已全检前未作业 " + type1 + " 单  |  已作业未全检后 " + type2 + " 单  |  已全检后未取走 " + type3 + " 单");
        divSummary.put("text", summaryText);
        elements.add(divSummary);

        Map<String, Object> hr = new HashMap<>();
        hr.put("tag", "hr");
        elements.add(hr);

        // 明细列表
        Map<String, Object> divList = new HashMap<>();
        divList.put("tag", "div");
        Map<String, Object> listText = new HashMap<>();
        listText.put("tag", "lark_md");
        listText.put("content", itemsText.toString().trim());
        divList.put("text", listText);
        elements.add(divList);

        card.put("elements", elements);

        Map<String, Object> body = new HashMap<>();
        body.put("msg_type", "interactive");
        body.put("card", card);

        try {
            String response = restTemplate.postForObject(webhookFullInspectionHandover, body, String.class);
            System.out.println("每日未完成提醒飞书推送返回: " + response);
        } catch (Exception e) {
            System.err.println("每日未完成提醒飞书推送失败: " + e.getMessage());
        }
    }


}
