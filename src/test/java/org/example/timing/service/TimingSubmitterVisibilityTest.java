package org.example.timing.service;

import org.example.timing.repository.TimingRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TimingSubmitterVisibilityTest {
    @Test
    void visibilityWriteTargetsOnlyNamedSubmitterAndDoesNotDeleteHistory() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        TimingRepository repo = new TimingRepository(jdbc);
        when(jdbc.update(anyString(), eq(1), eq("张三"))).thenReturn(1);
        when(jdbc.update(anyString(), eq(0), eq("张三"))).thenReturn(1);
        assertTrue(repo.setSubmitterHidden("张三", true));
        assertTrue(repo.setSubmitterHidden("张三", false));
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).update(sql.capture(), eq(1), eq("张三"));
        verify(jdbc).update(sql.capture(), eq(0), eq("张三"));
        for (String statement : sql.getAllValues()) {
            assertTrue(statement.matches("(?i)update\\s+timing_submitter\\s+set\\s+hidden=\\?\\s+where\\s+name=\\?"));
        }
        verifyNoMoreInteractions(jdbc);
    }

    @Test
    void publicRosterExcludesHiddenButManagementAndHistoryKeepThem() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        TimingRepository repo = new TimingRepository(jdbc);
        when(jdbc.queryForList(anyString())).thenReturn(Collections.emptyList());
        repo.submitters();
        repo.submitters(true);
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc, times(2)).queryForList(sql.capture());
        assertTrue(sql.getAllValues().get(0).contains("where hidden=0"));
        assertFalse(sql.getAllValues().get(1).contains("where hidden"));

        repo.reports("张三", "2026-11-14 00:00:00", "2026-11-14 23:59:59");
        ArgumentCaptor<String> history = ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForList(history.capture(), eq("张三"), eq("2026-11-14 00:00:00"), eq("2026-11-14 23:59:59"));
        assertFalse(history.getValue().contains("hidden"));
        assertTrue(history.getValue().contains("left join timing_submitter"));
    }

    @Test
    void existingHiddenSubmitterIsNotRecreatedOrRestoredByNewReports() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        TimingRepository repo = new TimingRepository(jdbc);
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq("张三"))).thenReturn(1);
        repo.ensureSubmitter(" 张三 ");
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForObject(sql.capture(), eq(Integer.class), eq("张三"));
        assertFalse(sql.getValue().contains("hidden"));
        verifyNoMoreInteractions(jdbc);
    }

    @Test
    void rejectsMissingNameOrUnknownSubmitterWithoutCreatingOne() {
        TimingRepository repo = mock(TimingRepository.class);
        TimingService service = new TimingService(repo, mock(TimingReportNotifyService.class));
        assertThrows(IllegalArgumentException.class, () -> service.setSubmitterHidden(" ", true));
        verifyNoInteractions(repo);
        assertThrows(IllegalArgumentException.class, () -> service.setSubmitterHidden("不存在", true));
        verify(repo).setSubmitterHidden("不存在", true);
        when(repo.setSubmitterHidden("张三", true)).thenReturn(true);
        assertDoesNotThrow(() -> service.setSubmitterHidden(" 张三 ", true));
        verify(repo).setSubmitterHidden("张三", true);
        verifyNoMoreInteractions(repo);
    }

    @Test
    void unchangedVisibilityIsIdempotentButMissingRowFails() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        TimingRepository repo = new TimingRepository(jdbc);
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq("张三"))).thenReturn(1);
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq("不存在"))).thenReturn(0);
        assertTrue(repo.setSubmitterHidden("张三", true));
        assertFalse(repo.setSubmitterHidden("不存在", true));
    }
}
