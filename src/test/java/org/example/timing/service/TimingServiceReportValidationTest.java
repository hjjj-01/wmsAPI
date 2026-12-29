package org.example.timing.service;

import org.example.timing.model.TimingReport;
import org.example.timing.repository.TimingRepository;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TimingServiceReportValidationTest {
    @Test
    void rejectsSubmitterWhoseGroupIsPacking() {
        TimingRepository repository = mock(TimingRepository.class);
        TimingService service = new TimingService(repository, mock(TimingReportNotifyService.class));
        Map<String, Object> roles = roles("出库组", "计件");
        roles.put("role", "压包员");
        when(repository.submitterRoles("张三")).thenReturn(roles);

        assertThrows(IllegalArgumentException.class, () -> service.addReport(report(" 张三 ")));
        verify(repository, never()).isSecondProject(any());
        verify(repository, never()).addReport(any(TimingReport.class));
    }

    @Test
    void rejectsShelvingGroupAndIgnoresOtherRoleFields() {
        TimingRepository repository = mock(TimingRepository.class);
        TimingService service = new TimingService(repository, mock(TimingReportNotifyService.class));
        Map<String, Object> shelving = roles("上架员", "其他");
        shelving.put("role", "上架员");
        when(repository.submitterRoles("李四")).thenReturn(shelving);
        assertThrows(IllegalArgumentException.class, () -> service.addReport(report("李四")));

        reset(repository);
        Map<String, Object> other = roles("压包员", "上架员");
        other.put("role", "出库员");
        when(repository.submitterRoles("王五")).thenReturn(other);
        when(repository.isSecondProject(1)).thenReturn(true);
        when(repository.hasOverlap("王五", "2026-12-17 08:00:00", "2026-12-17 09:00:00")).thenReturn(false);
        TimingReport allowed = report(" 王五 ");
        service.addReport(allowed);
        assertEquals("王五", allowed.getEmployee());
        verify(repository).addReport(allowed);
    }

    @Test
    void checksTheSubmitterRoleStoredInTheGroupColumn() {
        TimingRepository repository = mock(TimingRepository.class);
        TimingService service = new TimingService(repository, mock(TimingReportNotifyService.class));
        Map<String, Object> roles = roles("出库组", "计件");
        roles.put("role", "压包员");
        when(repository.submitterRoles("徐丹")).thenReturn(roles);

        assertThrows(IllegalArgumentException.class, () -> service.addReport(report("徐丹")));
        verify(repository, never()).addReport(any(TimingReport.class));
    }

    @Test
    void rejectsDisabledOrMissingSecondProjectBeforeInsert() {
        TimingRepository repository = mock(TimingRepository.class);
        TimingService service = new TimingService(repository, mock(TimingReportNotifyService.class));
        when(repository.submitterRoles("赵六")).thenReturn(roles("分拣", "出库"));
        when(repository.isSecondProject(1)).thenReturn(false);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> service.addReport(report("赵六")));
        assertEquals("只能提交二级项目", error.getMessage());
        verify(repository, never()).addReport(any(TimingReport.class));
    }

    private TimingReport report(String employee) {
        TimingReport report = new TimingReport();
        report.setProjectId(1);
        report.setEmployee(employee);
        report.setPieceCount("1件");
        report.setStartTime("2026-12-17 08:00:00");
        report.setEndTime("2026-12-17 09:00:00");
        return report;
    }

    private Map<String, Object> roles(String position, String positionType) {
        Map<String, Object> roles = new HashMap<>();
        roles.put("position", position);
        roles.put("positionType", positionType);
        return roles;
    }
}
