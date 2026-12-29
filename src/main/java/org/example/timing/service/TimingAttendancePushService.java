package org.example.timing.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.timing.repository.TimingPushRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import static org.example.timing.service.TimingPushCardBuilder.map;

@Service
public class TimingAttendancePushService {
    private final TimingAttendanceService attendance;
    private final TimingPushRepository repository;
    private final TimingPushTransport transport;
    private final TimingPushCardBuilder cardBuilder;
    private final ObjectMapper mapper;

    public TimingAttendancePushService(TimingAttendanceService attendance, TimingPushRepository repository,
            TimingPushTransport transport, TimingPushCardBuilder cardBuilder, ObjectMapper mapper) {
        this.attendance = attendance;
        this.repository = repository;
        this.transport = transport;
        this.cardBuilder = cardBuilder;
        this.mapper = mapper;
    }

    public Map<String, Object> preview(String type, String date) {
        Draft draft = build(type, date);
        Map<String, Object> result = map("type", type, "referenceDate", draft.referenceDate.toString(),
                "workDate", draft.workDate.toString(), "count", draft.employees.size(), "employees", draft.employees,
                "warnings", draft.warnings, "checkedAt", draft.checkedAt, "fetchedAt", draft.fetchedAt,
                "fingerprint", draft.fingerprint, "requestId", UUID.randomUUID().toString(),
                "destination", "daily".equals(type) ? "未登记名单工作流" : "指定飞书群（…64d9）");
        if ("daily".equals(type)) result.put("webhookPayload", draft.webhookPayload());
        return result;
    }

    public Map<String, Object> sendManual(String type, String date, String requestId, String fingerprint, String actor) {
        validate(type, date);
        try {
            if (!UUID.fromString(requestId).toString().equals(requestId)) throw new IllegalArgumentException();
        } catch (RuntimeException e) { throw new IllegalArgumentException("请先预览待发送名单"); }
        if (fingerprint == null || !fingerprint.matches("[0-9a-f]{64}")) throw new IllegalArgumentException("请先预览待发送名单");
        String key = "manual:" + requestId;
        Map<String, Object> previous = repository.find(key);
        if (previous != null) return previousReceipt(previous, type, date, fingerprint);
        Draft draft = build(type, date);
        if (!draft.fingerprint.equals(fingerprint)) throw new PushConflictException("名单已发生变化，请重新预览后发送");
        return deliver(key, draft, actor == null ? "manual" : actor);
    }

    public Map<String, Object> sendScheduled(String type, LocalDate referenceDate) {
        validate(type, referenceDate.toString());
        String key = "scheduled:" + type + ":" + referenceDate;
        Map<String, Object> previous = repository.find(key);
        if (previous != null) return previousReceipt(previous, type, referenceDate.toString(), null);
        return deliver(key, build(type, referenceDate.toString()), "scheduled");
    }

    @SuppressWarnings("unchecked")
    private Draft build(String type, String date) {
        LocalDate referenceDate = validate(type, date);
        transport.ensureConfigured(type);
        // The overdue reminder is for yesterday's work, not the intersection of two attendance days.
        LocalDate workDate = "overdue".equals(type) ? referenceDate.minusDays(1) : referenceDate;
        Map<String, Object> check = attendance.check(workDate.toString());
        List<Map<String, Object>> rows = (List<Map<String, Object>>) check.get("rows");
        if (rows == null) throw new IllegalStateException("核对结果不可用，未发送任何名单");
        List<Map<String, Object>> employees = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int ambiguous = 0;
        for (Map<String, Object> row : rows) {
            if ("ambiguous".equals(row.get("status"))) ambiguous++;
            if (!"missing".equals(row.get("status"))) continue;
            String name = text(row.get("employeeName"));
            if (name.isEmpty()) throw new IllegalStateException("核对结果缺少员工姓名，未发送");
            if (seen.add(name)) employees.add(map("employeeName", name,
                    "group", text(row.get("group")), "position", text(row.get("position"))));
        }
        employees.sort(Comparator.<Map<String, Object>, String>comparing(e -> text(e.get("group")))
                .thenComparing(e -> text(e.get("employeeName"))));
        List<String> warnings = new ArrayList<>();
        Object unmatched = check.get("unmatchedNames");
        if (unmatched instanceof List && !((List<?>) unmatched).isEmpty()) {
            warnings.add(((List<?>) unmatched).size() + " 名提交人未匹配通讯录，未纳入本次核对");
        }
        int noTasks = check.get("noTaskCount") instanceof Number ? ((Number) check.get("noTaskCount")).intValue() : 0;
        if (noTasks > 0) warnings.add(noTasks + " 名员工未返回当天考勤任务");
        if (ambiguous > 0) warnings.add(ambiguous + " 名同名员工待人工核对，未列为未登记");
        String fingerprint;
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(mapper.writeValueAsBytes(
                    map("type", type, "referenceDate", date, "employees", employees, "warnings", warnings)));
            StringBuilder value = new StringBuilder();
            for (byte b : hash) value.append(String.format("%02x", b & 0xff));
            fingerprint = value.toString();
        } catch (Exception e) { throw new IllegalStateException("发送预览生成失败"); }
        return new Draft(type, referenceDate, workDate, employees, warnings,
                text(check.get("checkedAt")), text(check.get("fetchedAt")), fingerprint);
    }

    private Map<String, Object> deliver(String key, Draft draft, String actor) {
        // Build every page before the first delivery, so a formatting failure cannot cause a partial send.
        List<Map<String, Object>> cards = "overdue".equals(draft.type) ? cardBuilder.build(draft) : Collections.emptyList();
        for (Map<String, Object> card : cards) {
            try {
                if (mapper.writeValueAsBytes(card).length > 28_000) throw new IllegalStateException("消息卡片过大，尚未发送，请调整员工资料长度后重试");
            } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                throw new IllegalStateException("群消息卡片生成失败，尚未发送");
            }
        }
        if (!repository.claim(key, draft.type, draft.referenceDate, draft.workDate, actor,
                draft.fingerprint, draft.employees.size(), FeishuTimingAttendanceClient.timestamp())) {
            return previousReceipt(repository.find(key), draft.type, draft.referenceDate.toString(),
                    key.startsWith("manual:") ? draft.fingerprint : null);
        }
        List<String> messageIds = new ArrayList<>();
        int delivered = 0;
        try {
            if ("daily".equals(draft.type)) {
                transport.sendWebhook(draft.webhookPayload());
                delivered = 1;
            } else {
                for (int i = 0; i < cards.size(); i++) {
                    messageIds.add(transport.sendCard(cards.get(i), key, i));
                    delivered++;
                }
            }
        } catch (RuntimeException failure) {
            boolean uncertain = delivered > 0 || !(failure instanceof TimingPushTransport.DeliveryException)
                    || ((TimingPushTransport.DeliveryException) failure).uncertain;
            String message = failure instanceof TimingPushTransport.DeliveryException ? failure.getMessage() : "发送失败，请先核对目标接收结果";
            if (delivered > 0) message = "已发出 " + delivered + " 页，后续发送失败；请核对群内消息。" + message;
            repository.finish(key, uncertain ? "UNKNOWN" : "FAILED", delivered, String.join(",", messageIds), message,
                    FeishuTimingAttendanceClient.timestamp());
            throw new IllegalStateException(message);
        }
        repository.finish(key, "SENT", delivered, String.join(",", messageIds), "", FeishuTimingAttendanceClient.timestamp());
        return map("status", "sent", "count", draft.employees.size(), "messageCount", delivered,
                "workDate", draft.workDate.toString(), "message", "发送成功");
    }

    private Map<String, Object> previousReceipt(Map<String, Object> previous, String type, String date, String fingerprint) {
        if (previous == null) throw new PushConflictException("已有发送任务，请稍后核对结果");
        if (!type.equals(text(previous.get("push_type"))) || !date.equals(text(previous.get("reference_date")))
                || (fingerprint != null && !fingerprint.equals(text(previous.get("payload_hash"))))) {
            throw new PushConflictException("发送请求与原预览不一致，请重新预览");
        }
        if ("SENT".equals(previous.get("status"))) {
            return map("status", "already_sent", "count", previous.get("employee_count"),
                    "messageCount", previous.get("message_count"), "workDate", text(previous.get("work_date")),
                    "message", "该请求已发送成功，未重复发送");
        }
        throw new PushConflictException("该请求已执行或正在执行（" + text(previous.get("status"))
                + "），请先核对接收结果；如确需再次发送，请重新预览");
    }

    private LocalDate validate(String type, String date) {
        if (!"daily".equals(type) && !"overdue".equals(type)) throw new IllegalArgumentException("推送类型无效");
        LocalDate day;
        try { day = LocalDate.parse(date == null ? "" : date); }
        catch (RuntimeException e) { throw new IllegalArgumentException("推送基准日期无效"); }
        if (day.isAfter(LocalDate.now(ZoneId.of("Asia/Shanghai")))) throw new IllegalArgumentException("不能推送未来日期");
        return day;
    }

    private static String text(Object value) { return value == null ? "" : String.valueOf(value).trim(); }
    public static class PushConflictException extends IllegalStateException {
        public PushConflictException(String message) { super(message); }
    }

    public static class Draft {
        public final String type;
        public final LocalDate referenceDate;
        public final LocalDate workDate;
        public final List<Map<String, Object>> employees;
        public final List<String> warnings;
        public final String checkedAt;
        public final String fetchedAt;
        public final String fingerprint;
        Draft(String type, LocalDate referenceDate, LocalDate workDate, List<Map<String, Object>> employees,
              List<String> warnings, String checkedAt, String fetchedAt, String fingerprint) {
            this.type = type; this.referenceDate = referenceDate; this.workDate = workDate;
            this.employees = employees; this.warnings = warnings; this.checkedAt = checkedAt;
            this.fetchedAt = fetchedAt; this.fingerprint = fingerprint;
        }
        public List<Map<String, String>> webhookPayload() {
            List<Map<String, String>> result = new ArrayList<>();
            for (Map<String, Object> person : employees) result.add(Collections.singletonMap("employeeName", text(person.get("employeeName"))));
            return result;
        }
    }
}
