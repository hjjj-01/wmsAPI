package org.example.timing.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import static org.example.timing.service.TimingPushCardBuilder.map;
import static org.junit.jupiter.api.Assertions.*;

class TimingPushCardBuilderTest {
    @Test void paginatesWithoutDroppingPeopleAndEscapesEmployeeText() throws Exception {
        List<Map<String, Object>> employees = new ArrayList<>();
        for (int i = 0; i < 80; i++) employees.add(map("employeeName", "人员" + i, "group", "一组", "position", "分拣"));
        employees.add(map("employeeName", "<at id=all>全体</at>*", "group", "[组]", "position", "<link>"));
        TimingAttendancePushService.Draft draft = new TimingAttendancePushService.Draft("overdue", LocalDate.of(2026, 11, 14),
                LocalDate.of(2026, 11, 13), employees, Collections.singletonList("1 名同名员工待核对"), "2026-11-14 21:08:00", "2026-11-14 21:07:40", "hash");
        List<Map<String, Object>> cards = new TimingPushCardBuilder().build(draft);
        assertEquals(3, cards.size());
        ObjectMapper mapper = new ObjectMapper();
        StringBuilder all = new StringBuilder();
        for (Map<String, Object> card : cards) {
            String json = mapper.writeValueAsString(card);
            assertTrue(json.getBytes(StandardCharsets.UTF_8).length < 28_000);
            assertTrue(json.contains("2026-11-13"));
            all.append(json);
        }
        for (int i = 0; i < 80; i++) assertTrue(all.toString().contains("**人员" + i + "**"));
        assertFalse(all.toString().contains("<at"));
        assertTrue(all.toString().contains("81 人"));
        assertTrue(all.toString().contains("同名员工待核对"));
    }
}
