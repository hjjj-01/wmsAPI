package org.example.timing.service;

import org.example.timing.repository.TimingRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TimingAttendanceServiceTest {
    @Test
    void matchesOnlySubmittersExcludesVoidedRegistrationsAndDoesNotGuessSameNameIdentity() {
        TimingRepository repo = mock(TimingRepository.class);
        FeishuTimingAttendanceClient client = mock(FeishuTimingAttendanceClient.class);
        TimingAttendanceService service = new TimingAttendanceService(repo, client);
        when(repo.submitters()).thenReturn(Arrays.asList(person(" 张三 "), person("李四"), person("王五"), person("赵六")));
        List<FeishuTimingAttendanceClient.Punches> employees = Arrays.asList(
                punch("1", "张三", false), punch("2", "李四", false),
                punch("3", "王五", true), punch("4", "王五", true), punch("5", "名单外员工", false));
        FeishuTimingAttendanceClient.Snapshot snapshot = new FeishuTimingAttendanceClient.Snapshot(
                new HashSet<>(Arrays.asList("张三", "李四", "王五", "赵六")), employees, Collections.singletonList("赵六"), "2026-11-14 08:00:00");
        when(client.query(eq(LocalDate.of(2026, 11, 14)), anySet())).thenReturn(snapshot);
        when(repo.attendanceRegistrations("2026-11-14 00:00:00", "2026-11-15 00:00:00"))
                .thenReturn(Arrays.asList(report("张三", 2, 1), report("李四", 0, 2), report("王五", 3, 0)))
                .thenReturn(Arrays.asList(report("张三", 2, 1), report("李四", 1, 2), report("王五", 3, 0)));
        Map<String, Object> result = service.check("2026-11-14");
        List<Map<String, Object>> rows = rows(result);
        assertEquals(4, rows.size());
        assertEquals("李四", rows.get(0).get("employeeName"));
        assertEquals("missing", rows.get(0).get("status"));
        assertEquals(2, rows.get(0).get("voidedCount"));
        assertEquals("ambiguous", rows.get(1).get("status"));
        assertNull(rows.get(1).get("reportCount"));
        assertEquals("registered", rows.get(3).get("status"));
        assertEquals(2, rows.get(3).get("reportCount"));
        assertEquals(0, rows(service.check("2026-11-14")).stream().filter(r -> "missing".equals(r.get("status"))).count());
        verify(repo, times(2)).attendanceRegistrations("2026-11-14 00:00:00", "2026-11-15 00:00:00");
    }

    @Test
    void emptySubmittersAndInvalidDatesDoNotCallFeishu() {
        TimingRepository repo = mock(TimingRepository.class);
        FeishuTimingAttendanceClient client = mock(FeishuTimingAttendanceClient.class);
        TimingAttendanceService service = new TimingAttendanceService(repo, client);
        when(repo.submitters()).thenReturn(Collections.emptyList());
        assertTrue(rows(service.check("2026-11-14")).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.check("2026-02-30"));
        assertThrows(IllegalArgumentException.class, () -> service.check("2999-01-01"));
        verifyNoInteractions(client);
    }

    private static Map<String, Object> person(String name) { Map<String, Object> p = new HashMap<>(); p.put("name", name); return p; }
    private static Map<String, Object> report(String name, int count, int voided) {
        Map<String, Object> r = new HashMap<>(); r.put("employee", name); r.put("reportCount", count); r.put("voidedCount", voided); return r;
    }
    private static FeishuTimingAttendanceClient.Punches punch(String id, String name, boolean ambiguous) {
        FeishuTimingAttendanceClient.Punches p = new FeishuTimingAttendanceClient.Punches(id, name);
        p.present = true; p.taskReturned = true; p.ambiguousName = ambiguous; return p;
    }
    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> rows(Map<String, Object> result) { return (List<Map<String, Object>>) result.get("rows"); }
}
