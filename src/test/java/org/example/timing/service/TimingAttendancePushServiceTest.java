package org.example.timing.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.timing.repository.TimingPushRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.time.LocalDate;
import java.util.*;
import static org.example.timing.service.TimingPushCardBuilder.map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TimingAttendancePushServiceTest {
    private TimingAttendanceService attendance;
    private TimingPushRepository repository;
    private TimingPushTransport transport;
    private TimingAttendancePushService service;

    @BeforeEach void setup() {
        attendance = mock(TimingAttendanceService.class);
        repository = mock(TimingPushRepository.class);
        transport = mock(TimingPushTransport.class);
        service = new TimingAttendancePushService(attendance, repository, transport, new TimingPushCardBuilder(), new ObjectMapper());
        when(repository.find(anyString())).thenReturn(null);
        when(repository.claim(anyString(), anyString(), any(), any(), anyString(), anyString(), anyInt(), anyString())).thenReturn(true);
        when(transport.sendCard(anyMap(), anyString(), anyInt())).thenReturn("test-message");
    }

    private Map<String, Object> check(Map<String, Object>... rows) {
        return map("rows", Arrays.asList(rows), "unmatchedNames", Collections.emptyList(), "noTaskCount", 0,
                "checkedAt", "2026-11-14 21:08:00", "fetchedAt", "2026-11-14 21:07:30");
    }
    private Map<String, Object> person(String name, String status) {
        return map("employeeName", name, "status", status, "group", "一组", "position", "分拣");
    }
    private Map<String, Object> send(Map<String, Object> draft) {
        return service.sendManual(draft.get("type").toString(), draft.get("referenceDate").toString(),
                draft.get("requestId").toString(), draft.get("fingerprint").toString(), "tester");
    }

    @Test void webhookIsAnUnwrappedNameObjectArrayAndExcludesRegisteredAndAmbiguousPeople() {
        when(attendance.check("2026-11-14")).thenReturn(check(person("张三", "missing"), person("张三", "missing"),
                person("李四", "registered"), person("同名", "ambiguous")));
        Map<String, Object> preview = service.preview("daily", "2026-11-14");
        assertEquals(Collections.singletonList(Collections.singletonMap("employeeName", "张三")), preview.get("webhookPayload"));
        assertEquals(1, send(preview).get("count"));
        verify(transport).sendWebhook(Collections.singletonList(Collections.singletonMap("employeeName", "张三")));
        verify(transport, never()).sendCard(anyMap(), anyString(), anyInt());
    }

    @Test void overdueQueriesOnlyYesterdayAndIncludesThoseWhoDidNotClockInToday() {
        when(attendance.check("2026-11-13")).thenReturn(check(person("昨日缺登记", "missing"), person("今天补录昨日", "registered")));
        Map<String, Object> draft = service.preview("overdue", "2026-11-14");
        assertEquals("2026-11-13", draft.get("workDate"));
        assertEquals(1, draft.get("count"));
        send(draft);
        verify(attendance, times(2)).check("2026-11-13");
        verify(attendance, never()).check("2026-11-14");
        ArgumentCaptor<Map> card = ArgumentCaptor.forClass(Map.class);
        verify(transport).sendCard(card.capture(), anyString(), eq(0));
        assertTrue(card.getValue().toString().contains("昨日缺登记"));
        assertFalse(card.getValue().toString().contains("今天补录昨日"));
    }

    @Test void newlyCompletedRegistrationInvalidatesPreviewBeforeClaimOrSending() {
        when(attendance.check("2026-11-13")).thenReturn(check(person("张三", "missing")), check(person("张三", "registered")));
        Map<String, Object> draft = service.preview("overdue", "2026-11-14");
        assertThrows(TimingAttendancePushService.PushConflictException.class, () -> send(draft));
        verify(repository, never()).claim(anyString(), anyString(), any(), any(), anyString(), anyString(), anyInt(), anyString());
        verify(transport, never()).sendCard(anyMap(), anyString(), anyInt());
    }

    @Test void successfulManualRequestAndScheduledDateAreIdempotent() {
        when(attendance.check("2026-11-14")).thenReturn(check(person("张三", "missing")));
        Map<String, Object> draft = service.preview("daily", "2026-11-14");
        Map<String, Object> stored = map("push_type", "daily", "reference_date", "2026-11-14", "work_date", "2026-11-14",
                "payload_hash", draft.get("fingerprint"), "employee_count", 1, "status", "SENT", "message_count", 1);
        when(repository.find("manual:" + draft.get("requestId"))).thenReturn(stored);
        when(repository.find("scheduled:daily:2026-11-14")).thenReturn(stored);
        assertEquals("already_sent", send(draft).get("status"));
        assertEquals("already_sent", service.sendScheduled("daily", LocalDate.of(2026, 11, 14)).get("status"));
        verify(transport, never()).sendWebhook(anyList());
        verify(attendance, times(1)).check(anyString());
    }

    @Test void losingConcurrentClaimDoesNotDeliver() {
        when(attendance.check("2026-11-14")).thenReturn(check(person("张三", "missing")));
        Map<String, Object> draft = service.preview("daily", "2026-11-14");
        when(repository.claim(anyString(), anyString(), any(), any(), anyString(), anyString(), anyInt(), anyString())).thenReturn(false);
        when(repository.find("manual:" + draft.get("requestId"))).thenReturn(null, map("push_type", "daily", "reference_date", "2026-11-14",
                "payload_hash", draft.get("fingerprint"), "status", "SENDING"));
        assertThrows(TimingAttendancePushService.PushConflictException.class, () -> send(draft));
        verify(transport, never()).sendWebhook(anyList());
    }

    @Test void timeoutMarksUncertainAndDoesNotAutomaticallyRetry() {
        when(attendance.check("2026-11-14")).thenReturn(check(person("张三", "missing")));
        doThrow(new TimingPushTransport.DeliveryException("timeout", true)).when(transport).sendWebhook(anyList());
        Map<String, Object> draft = service.preview("daily", "2026-11-14");
        assertThrows(IllegalStateException.class, () -> send(draft));
        verify(repository).finish(startsWith("manual:"), eq("UNKNOWN"), eq(0), eq(""), eq("timeout"), anyString());
        verify(transport, times(1)).sendWebhook(anyList());
    }

    @Test void emptyListSendsEmptyArrayAndUpstreamQueryFailureSendsNothing() {
        when(attendance.check("2026-11-14")).thenReturn(check());
        send(service.preview("daily", "2026-11-14"));
        verify(transport).sendWebhook(Collections.emptyList());
        when(attendance.check("2026-11-13")).thenThrow(new IllegalStateException("飞书查询失败"));
        assertThrows(IllegalStateException.class, () -> service.sendScheduled("overdue", LocalDate.of(2026, 11, 14)));
        verify(transport, never()).sendCard(anyMap(), anyString(), anyInt());
    }
}
