package org.example.timing.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sends notifications for timing-report operations which need to be visible
 * outside of the application.  This is kept separate from the existing
 * Feishu integrations so that timing-report changes do not alter their
 * payloads or webhook configuration.
 */
@Service
public class TimingReportNotifyService {
    private final RestTemplate restTemplate;
    private final String webhook;

    public TimingReportNotifyService(
            RestTemplate restTemplate,
            @Value("${feishu.webhookTimingReportVoid:https://open.feishu.cn/open-apis/bot/v2/hook/ae7cfed9-361c-416d-9cea-fc430e2a2c7b}") String webhook) {
        this.restTemplate = restTemplate;
        this.webhook = webhook;
    }

    /**
     * Sends a clear card describing the report that has just been voided.
     * Notification failures are logged and deliberately do not roll back the
     * database update: the employee's void action must remain effective even
     * when Feishu is temporarily unavailable.
     */
    public void notifyVoided(Map<String, Object> report) {
        if (report == null || webhook == null || webhook.trim().isEmpty()) {
            return;
        }

        String employee = value(report, "employee");
        String secondProject = value(report, "secondName");
        if (secondProject.isEmpty()) {
            secondProject = value(report, "projectName");
        }
        String startTime = value(report, "start_time");
        if (startTime.isEmpty()) {
            startTime = value(report, "startTime");
        }
        String endTime = value(report, "end_time");
        if (endTime.isEmpty()) {
            endTime = value(report, "endTime");
        }

        Map<String, Object> card = new HashMap<>();
        Map<String, Object> config = new HashMap<>();
        config.put("wide_screen_mode", true);
        card.put("config", config);

        Map<String, Object> header = new HashMap<>();
        Map<String, String> title = new HashMap<>();
        title.put("tag", "plain_text");
        title.put("content", "计时汇报作废通知");
        header.put("title", title);
        header.put("template", "red");
        card.put("header", header);

        List<Object> elements = new ArrayList<>();
        elements.add(fieldsElement(
                field("员工", employee),
                field("二级项目", secondProject)));
        elements.add(fieldsElement(
                field("开始时间", startTime),
                field("结束时间", endTime)));

        Map<String, Object> divider = new HashMap<>();
        divider.put("tag", "hr");
        elements.add(divider);

        Map<String, Object> note = new HashMap<>();
        note.put("tag", "div");
        Map<String, String> noteText = new HashMap<>();
        noteText.put("tag", "lark_md");
        noteText.put("content", "该条汇报已由员工操作作废，工时已修改为 **0**，后台仍保留原始记录。");
        note.put("text", noteText);
        elements.add(note);
        card.put("elements", elements);

        Map<String, Object> body = new HashMap<>();
        body.put("msg_type", "interactive");
        body.put("card", card);

        try {
            restTemplate.postForObject(webhook, body, String.class);
        } catch (Exception exception) {
            // The data update has already succeeded; do not turn a Feishu
            // outage into a failed void request.
            System.err.println("计时汇报作废飞书推送失败: " + exception.getMessage());
        }
    }

    private Map<String, Object> field(String label, String value) {
        Map<String, Object> field = new HashMap<>();
        field.put("is_short", true);
        Map<String, String> text = new HashMap<>();
        text.put("tag", "lark_md");
        text.put("content", "**" + label + "**\n" + (value.isEmpty() ? "-" : value));
        field.put("text", text);
        return field;
    }

    private Map<String, Object> fieldsElement(Map<String, Object> first, Map<String, Object> second) {
        Map<String, Object> element = new HashMap<>();
        element.put("tag", "div");
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(first);
        fields.add(second);
        element.put("fields", fields);
        return element;
    }

    private String value(Map<String, Object> report, String key) {
        Object value = report.get(key);
        if (value == null) {
            for (Map.Entry<String, Object> entry : report.entrySet()) {
                if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                    value = entry.getValue();
                    break;
                }
            }
        }
        return value == null ? "" : String.valueOf(value);
    }
}
