package org.example.timing.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Read-only, on-demand attendance. Only timing submitters are sent to the attendance API. */
@Component
public class    FeishuTimingAttendanceClient {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final RestTemplate http;
    private final String baseUrl;
    private final String appId;
    private final String appSecret;
    private String token;
    private long tokenExpiresAt;
    private long directoryExpiresAt;
    private String directoryFetchedAt;
    private Map<String, Member> directory = Collections.emptyMap();
    private final Map<LocalDate, Snapshot> snapshots = new LinkedHashMap<>();
    private long nextRequestAt;

    public FeishuTimingAttendanceClient(
            RestTemplateBuilder builder,
            @Value("${feishu.timing-attendance.base-url:${FEISHU_BASE_URL:https://open.feishu.cn/open-apis}}") String baseUrl,
            @Value("${feishu.timing-attendance.app-id:${FEISHU_APP_ID:}}") String appId,
            @Value("${feishu.timing-attendance.app-secret:${FEISHU_APP_SECRET:}}") String appSecret) {
        this.http = builder.setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(15)).build();
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.appId = appId.trim();
        this.appSecret = appSecret.trim();
    }

    // Serializes refreshes so simultaneous dialog opens share a single successful fetch.
    public synchronized Snapshot query(LocalDate day, Set<String> names) {
        long now = System.currentTimeMillis();
        Snapshot cached = snapshots.get(day);
        if (cached != null && now < cached.expiresAt && cached.names.equals(names)) return cached;
        if (appId.isEmpty() || appSecret.isEmpty()) {
            throw new IllegalStateException("尚未配置计时打卡查询的飞书应用，请配置 FEISHU_APP_ID 和 FEISHU_APP_SECRET");
        }
        Budget budget = new Budget();
        if (now >= directoryExpiresAt) loadDirectory(budget);

        List<Punches> employees = new ArrayList<>();
        Set<String> matchedNames = new HashSet<>();
        Map<String, Integer> nameCounts = new HashMap<>();
        for (Member member : directory.values()) {
            if (names.contains(member.name)) {
                employees.add(new Punches(member.id, member.name));
                matchedNames.add(member.name);
                nameCounts.merge(member.name, 1, Integer::sum);
            }
        }
        employees.sort(Comparator.comparing(p -> p.employeeId));
        int date = Integer.parseInt(day.format(DateTimeFormatter.BASIC_ISO_DATE));
        for (int offset = 0; offset < employees.size(); offset += 50) {
            List<Punches> batch = employees.subList(offset, Math.min(offset + 50, employees.size()));
            Map<String, Punches> byId = new HashMap<>();
            for (Punches p : batch) byId.put(p.employeeId, p);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("user_ids", new ArrayList<>(byId.keySet()));
            body.put("check_date_from", date);
            body.put("check_date_to", date);
            body.put("ignore_invalid_users", true);
            JsonNode data = request("/attendance/v1/user_tasks/query?employee_type=employee_id",
                    HttpMethod.POST, body, budget).path("data");
            for (JsonNode task : array(data, "user_task_results")) {
                String id = text(task, "user_id");
                if (id.isEmpty()) id = text(task, "employee_id");
                Punches punches = byId.get(id);
                if (punches == null) throw new IllegalStateException("飞书考勤返回的员工 ID 与通讯录不一致，请核对应用权限及 ID 类型");
                String taskDate = text(task, "day");
                if (!taskDate.isEmpty() && !taskDate.equals(String.valueOf(date))) {
                    throw new IllegalStateException("飞书考勤返回日期与查询日期不一致");
                }
                punches.taskReturned = true;
                for (JsonNode record : array(task, "records")) {
                    punches.add(record.path("check_in_record"), "in");
                    punches.add(record.path("check_out_record"), "out");
                }
            }
        }
        for (Punches p : employees) p.ambiguousName = nameCounts.get(p.employeeName) > 1;
        List<String> unmatched = new ArrayList<>(names);
        unmatched.removeAll(matchedNames);
        Collections.sort(unmatched);
        Snapshot snapshot = new Snapshot(names, employees, unmatched, directoryFetchedAt);
        if (snapshots.size() >= 16) snapshots.remove(snapshots.keySet().iterator().next());
        snapshots.put(day, snapshot);
        return snapshot;
    }

    private void loadDirectory(Budget budget) {
        Map<String, Member> members = new LinkedHashMap<>();
        Set<String> departments = new LinkedHashSet<>();
        Set<String> directUsers = new LinkedHashSet<>();
        String cursor = "";
        Set<String> seen = new HashSet<>();
        do {
            JsonNode data = request(directoryPath("/contact/v3/scopes", null, cursor),
                    HttpMethod.GET, null, budget).path("data");
            for (JsonNode id : array(data, "department_ids")) departments.add(id.asText());
            for (JsonNode id : array(data, "user_ids")) directUsers.add(id.asText());
            cursor = nextCursor(data, seen);
        } while (!cursor.isEmpty());
        for (String department : departments) {
            cursor = "";
            seen.clear();
            do {
                JsonNode data = request(directoryPath("/contact/v3/users/find_by_department", department, cursor),
                        HttpMethod.GET, null, budget).path("data");
                for (JsonNode item : array(data, "items")) addMember(members, item);
                cursor = nextCursor(data, seen);
            } while (!cursor.isEmpty());
        }
        // A scope may authorize individual users in addition to departments.
        for (String id : directUsers) {
            if (!members.containsKey(id)) {
                String path = UriComponentsBuilder.fromPath("/contact/v3/users/{id}")
                        .queryParam("user_id_type", "user_id").buildAndExpand(id).encode().toUriString();
                JsonNode data = request(path, HttpMethod.GET, null, budget).path("data");
                addMember(members, data.path("user"));
            }
        }
        // Replace the directory only after every page succeeds. Never expose partial results.
        directory = members;
        directoryFetchedAt = timestamp();
        directoryExpiresAt = System.currentTimeMillis() + 30 * 60_000L;
    }

    private void addMember(Map<String, Member> members, JsonNode item) {
        String id = text(item, "user_id");
        String name = text(item, "name");
        if (id.isEmpty() || name.isEmpty()) {
            throw new IllegalStateException("飞书通讯录缺少 user_id 或姓名，请检查用户 ID 读取权限");
        }
        members.putIfAbsent(id, new Member(id, name));
    }

    private String directoryPath(String path, String department, String cursor) {
        UriComponentsBuilder uri = UriComponentsBuilder.fromPath(path)
                .queryParam("user_id_type", "user_id")
                .queryParam("department_id_type", "open_department_id")
                .queryParam("page_size", 50);
        if (department != null) uri.queryParam("department_id", department);
        if (!cursor.isEmpty()) uri.queryParam("page_token", cursor);
        return uri.build().encode().toUriString();
    }

    private String nextCursor(JsonNode data, Set<String> seen) {
        if (!data.path("has_more").asBoolean(false)) return "";
        String cursor = text(data, "page_token");
        if (cursor.isEmpty() || !seen.add(cursor)) throw new IllegalStateException("飞书通讯录分页异常，未完成核对");
        return cursor;
    }

    private JsonNode request(String path, HttpMethod method, Object body, Budget budget) {
        ensureToken(budget);
        JsonNode response = exchange(path, method, body, token, budget);
        // One token renewal only; no unbounded retry of upstream errors.
        int code = response.path("code").asInt(-1);
        if (code == 99991663 || code == 99991668) {
            tokenExpiresAt = 0;
            ensureToken(budget);
            response = exchange(path, method, body, token, budget);
        }
        ensureSuccess(response, path);
        if (!response.path("data").isObject()) throw new IllegalStateException("飞书返回数据结构异常，未完成核对");
        return response;
    }

    private void ensureToken(Budget budget) {
        if (token != null && System.currentTimeMillis() < tokenExpiresAt) return;
        String path = "/auth/v3/tenant_access_token/internal";
        JsonNode response = exchange(path, HttpMethod.POST, new Credentials(appId, appSecret), null, budget);
        ensureSuccess(response, path);
        token = text(response, "tenant_access_token");
        if (token.isEmpty()) throw new IllegalStateException("飞书未返回访问令牌");
        tokenExpiresAt = System.currentTimeMillis() + Math.max(0, response.path("expire").asLong(7200) - 120) * 1000L;
    }

    private JsonNode exchange(String path, HttpMethod method, Object body, String bearer, Budget budget) {
        if (++budget.requests > 400 || System.currentTimeMillis() > budget.deadline) {
            throw new IllegalStateException("飞书查询超过本次请求上限，请检查通讯录范围后重试");
        }
        long delay = nextRequestAt - System.currentTimeMillis();
        if (delay > 0) {
            try { Thread.sleep(delay); }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("打卡查询已中断");
            }
        }
        nextRequestAt = System.currentTimeMillis() + 150;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (bearer != null) headers.setBearerAuth(bearer);
        try {
            JsonNode response = http.exchange(URI.create(baseUrl + path), method,
                    new HttpEntity<>(body, headers), JsonNode.class).getBody();
            if (response == null) throw new IllegalStateException("飞书返回空响应，未完成核对");
            return response;
        } catch (RestClientException e) {
            // Do not propagate upstream bodies, request headers or credentials to logs/the UI.
            throw new IllegalStateException("飞书接口请求失败，请检查网络、应用权限或限流后重试");
        }
    }

    private void ensureSuccess(JsonNode response, String path) {
        if (response.path("code").asInt(-1) != 0) {
            throw new IllegalStateException("飞书接口 " + path.split("\\?")[0]
                    + " 返回错误码 " + response.path("code").asInt(-1) + "，请检查应用权限、可见范围或限流");
        }
    }

    private static Iterable<JsonNode> array(JsonNode data, String field) {
        JsonNode value = data.path(field);
        if (value.isMissingNode() || value.isNull()) return Collections.emptyList();
        if (!value.isArray()) throw new IllegalStateException("飞书返回列表结构异常，未完成核对");
        return value;
    }

    private static String text(JsonNode value, String key) { return value.path(key).asText("").trim(); }
    static String timestamp() { return LocalDateTime.now(ZONE).format(TIME); }

    private static class Budget {
        int requests;
        final long deadline = System.currentTimeMillis() + 90_000;
    }
    // RestTemplate DEBUG logging formats the body with toString(); never print app secrets.
    private static class Credentials {
        public final String app_id;
        public final String app_secret;
        Credentials(String appId, String appSecret) { app_id = appId; app_secret = appSecret; }
        @Override public String toString() { return "Feishu credentials [redacted]"; }
    }
    private static class Member {
        final String id;
        final String name;
        Member(String id, String name) { this.id = id; this.name = name; }
    }

    public static class Snapshot {
        final Set<String> names;
        public final List<Punches> employees;
        public final List<String> unmatchedNames;
        public final String fetchedAt;
        public final String directoryFetchedAt;
        final long expiresAt;
        Snapshot(Set<String> names, List<Punches> employees, List<String> unmatchedNames, String directoryFetchedAt) {
            this.names = new HashSet<>(names);
            this.employees = employees;
            this.unmatchedNames = unmatchedNames;
            this.fetchedAt = timestamp();
            this.directoryFetchedAt = directoryFetchedAt;
            this.expiresAt = System.currentTimeMillis() + 60_000;
        }
    }

    public static class Punches {
        public final String employeeId;
        public final String employeeName;
        public boolean ambiguousName;
        public boolean taskReturned;
        public boolean present;
        public String firstCheckTime = "";
        public String lastCheckTime = "";
        private final Set<String> recordKeys = new HashSet<>();
        Punches(String id, String name) { this.employeeId = id; this.employeeName = name; }
        public int punchCount() { return recordKeys.size(); }

        private void add(JsonNode record, String type) {
            String id = text(record, "record_id");
            String rawTime = text(record, "check_time");
            if ("0".equals(id)) id = "";
            if ("0".equals(rawTime) || "-1".equals(rawTime)) rawTime = "";
            if (id.isEmpty() && rawTime.isEmpty()) return;
            present = true;
            recordKeys.add(id.isEmpty() ? type + ":" + rawTime : id);
            String time = formatCheckTime(rawTime);
            if (!time.isEmpty()) {
                if (firstCheckTime.isEmpty() || time.compareTo(firstCheckTime) < 0) firstCheckTime = time;
                if (lastCheckTime.isEmpty() || time.compareTo(lastCheckTime) > 0) lastCheckTime = time;
            }
        }

        private String formatCheckTime(String value) {
            if (value.isEmpty()) return "";
            try {
                long epoch = Long.parseLong(value);
                if (epoch <= 0) return "";
                Instant instant = value.length() > 10 ? Instant.ofEpochMilli(epoch) : Instant.ofEpochSecond(epoch);
                return instant.atZone(ZONE).format(TIME);
            } catch (RuntimeException ignored) {
                try { return OffsetDateTime.parse(value).atZoneSameInstant(ZONE).format(TIME); }
                catch (RuntimeException ignoredAgain) {
                    try { return LocalDateTime.parse(value.replace(' ', 'T')).format(TIME); }
                    catch (RuntimeException invalidTime) { return ""; }
                }
            }
        }
    }
}
