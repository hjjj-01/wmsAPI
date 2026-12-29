package org.example.timing.service;

import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class TimingPushCardBuilder {
    private static final int PAGE_SIZE = 35;

    public List<Map<String, Object>> build(TimingAttendancePushService.Draft draft) {
        List<Map<String, Object>> cards = new ArrayList<>();
        int pages = Math.max(1, (draft.employees.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        for (int page = 0; page < pages; page++) {
            Map<String, Object> card = map("config", map("wide_screen_mode", true),
                    "header", map("template", draft.employees.isEmpty() ? "green" : "orange",
                            "title", map("tag", "plain_text", "content", "昨日登记 · 补录提醒")));
            List<Map<String, Object>> elements = new ArrayList<>();
            elements.add(markdown("**待补登记日期：" + draft.workDate + "**\n"
                    + "核对基准日：" + draft.referenceDate + "  ·  截至核对时仍未补录\n"
                    + "昨日已打卡但无该日有效登记：**" + draft.employees.size() + " 人**"));
            elements.add(map("tag", "hr"));
            if (draft.employees.isEmpty()) {
                elements.add(markdown(" **本次核对未发现待补登记员工**"));
            } else {
                Map<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
                for (Map<String, Object> employee : draft.employees.subList(page * PAGE_SIZE,
                        Math.min((page + 1) * PAGE_SIZE, draft.employees.size()))) {
                    String group = clean(employee.get("group"));
                    groups.computeIfAbsent(group.isEmpty() ? "未设置组别" : group, key -> new ArrayList<>()).add(employee);
                }
                for (Map.Entry<String, List<Map<String, Object>>> group : groups.entrySet()) {
                    StringBuilder text = new StringBuilder("**" + group.getKey() + "**\n");
                    for (Map<String, Object> employee : group.getValue()) {
                        String position = clean(employee.get("position"));
                        text.append("• **").append(clean(employee.get("employeeName"))).append("**");
                        if (!position.isEmpty()) text.append("　").append(position);
                        text.append("\n");
                    }
                    elements.add(markdown(text.toString().trim()));
                }
                elements.add(map("tag", "hr"));
                elements.add(markdown("请相关负责人核对并提醒补录 **" + draft.workDate + "** 的登记。\n"
                        + "今日补录昨日工作记录后，重新核对即可从名单中排除。"));
            }
            elements.add(map("tag", "note", "elements", Collections.singletonList(
                    map("tag", "plain_text", "content", "核对时间：" + draft.checkedAt + "（北京时间）"
                            + " · 打卡采集：" + draft.fetchedAt + "\n"
                            + "仅含未隐藏提交人；作废登记不计入。"
                            + (draft.warnings.isEmpty() ? "" : "\n" + String.join("；", draft.warnings))
                            + (pages > 1 ? "\n第 " + (page + 1) + " / " + pages + " 页" : "")))));
            card.put("elements", elements);
            cards.add(card);
        }
        return cards;
    }

    private Map<String, Object> markdown(String content) {
        return map("tag", "div", "text", map("tag", "lark_md", "content", content));
    }

    // Employee-maintained text must not create mentions, links or markdown directives in a card.
    private String clean(Object value) {
        return value == null ? "" : String.valueOf(value).trim().replaceAll("[\\r\\n\\t]", " ")
                .replace("&", "＆").replace("<", "＜").replace(">", "＞")
                .replace("*", "＊").replace("_", "＿").replace("`", "｀")
                .replace("[", "［").replace("]", "］");
    }

    static Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put(String.valueOf(pairs[i]), pairs[i + 1]);
        return result;
    }
}
