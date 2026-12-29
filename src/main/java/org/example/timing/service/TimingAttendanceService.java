package org.example.timing.service;

import org.example.timing.repository.TimingRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Service
public class TimingAttendanceService {
    private final TimingRepository repository;
    private final FeishuTimingAttendanceClient client;

    public TimingAttendanceService(TimingRepository repository, FeishuTimingAttendanceClient client) {
        this.repository = repository;
        this.client = client;
    }

    public Map<String, Object> check(String date) {
        LocalDate day;
        try { day = LocalDate.parse(date == null ? "" : date); }
        catch (RuntimeException e) { throw new IllegalArgumentException("请选择有效的核对日期（YYYY-MM-DD）"); }
        if (day.isAfter(LocalDate.now(ZoneId.of("Asia/Shanghai")))) {
            throw new IllegalArgumentException("核对日期不能晚于今天");
        }
        Set<String> names = new LinkedHashSet<>();
        Map<String, Map<String, Object>> people = new HashMap<>();
        for (Map<String, Object> person : repository.submitters()) {
            String name = text(person.get("name"));
            if (!name.isEmpty()) {
                names.add(name);
                people.put(name, person);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("date", day.toString());
        result.put("submitterCount", names.size());
        List<Map<String, Object>> rows = new ArrayList<>();
        result.put("rows", rows);
        result.put("unmatchedNames", Collections.emptyList());
        result.put("noTaskCount", 0);
        result.put("fetchedAt", "");
        result.put("directoryFetchedAt", "");
        if (!names.isEmpty()) {
            FeishuTimingAttendanceClient.Snapshot snapshot = client.query(day, names);
            // Always query registrations anew, even when punch data comes from the short-lived cache.
            Map<String, Map<String, Object>> registrations = new HashMap<>();
            for (Map<String, Object> report : repository.attendanceRegistrations(
                    day + " 00:00:00", day.plusDays(1) + " 00:00:00")) {
                registrations.put(text(report.get("employee")), report);
            }
            int noTask = 0;
            for (FeishuTimingAttendanceClient.Punches p : snapshot.employees) {
                // Recheck scope at the service boundary: cached/upstream records cannot expand it.
                if (!names.contains(p.employeeName)) continue;
                if (!p.taskReturned) noTask++;
                if (!p.present) continue;
                Map<String, Object> report = registrations.getOrDefault(p.employeeName, Collections.emptyMap());
                int reportCount = number(report.get("reportCount"));
                int voidedCount = number(report.get("voidedCount"));
                String status = p.ambiguousName ? "ambiguous" : reportCount > 0 ? "registered" : "missing";
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("employeeId", p.employeeId);
                row.put("employeeName", p.employeeName);
                Map<String, Object> person = people.get(p.employeeName);
                // Keep the labels consistent with the current timing summary table.
                row.put("group", person.get("position"));
                row.put("position", person.get("group"));
                row.put("positionType", person.get("positionType"));
                row.put("firstCheckTime", p.firstCheckTime);
                row.put("lastCheckTime", p.lastCheckTime);
                row.put("punchCount", p.punchCount());
                row.put("status", status);
                // A name alone cannot attribute registrations to either of two same-name users.
                row.put("reportCount", p.ambiguousName ? null : reportCount);
                row.put("voidedCount", p.ambiguousName ? null : voidedCount);
                rows.add(row);
            }
            result.put("unmatchedNames", snapshot.unmatchedNames);
            result.put("noTaskCount", noTask);
            result.put("fetchedAt", snapshot.fetchedAt);
            result.put("directoryFetchedAt", snapshot.directoryFetchedAt);
        }
        rows.sort(Comparator.<Map<String, Object>>comparingInt(row -> statusOrder(text(row.get("status"))))
                .thenComparing(row -> text(row.get("employeeName")))
                .thenComparing(row -> text(row.get("employeeId"))));
        result.put("checkedAt", FeishuTimingAttendanceClient.timestamp());
        return result;
    }

    private static int statusOrder(String status) { return "missing".equals(status) ? 0 : "ambiguous".equals(status) ? 1 : 2; }
    private static String text(Object value) { return value == null ? "" : String.valueOf(value).trim(); }
    private static int number(Object value) { return value instanceof Number ? ((Number) value).intValue() : 0; }
}
