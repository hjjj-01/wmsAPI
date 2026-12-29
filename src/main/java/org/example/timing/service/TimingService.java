package org.example.timing.service;

import org.example.timing.model.TimingProject;
import org.example.timing.model.TimingReport;
import org.example.timing.repository.TimingRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class TimingService {
    private final TimingRepository repo;
    private final TimingReportNotifyService reportNotifyService;

    public TimingService(TimingRepository repo, TimingReportNotifyService reportNotifyService) {
        this.repo = repo;
        this.reportNotifyService = reportNotifyService;
    }
    public List<Map<String, Object>> projects() { return repo.projects(Boolean.TRUE); }
    public List<Map<String, Object>> projects(Boolean enabledOnly) { return repo.projects(enabledOnly); }
    public void addProject(TimingProject p) { if (p != null && (p.getLevel() == null || p.getLevel() == 1)) p.setParentId(0); repo.addProject(p); }
    public void updateProject(TimingProject p) { repo.updateProject(p); }
    public void deleteProject(Integer id) { repo.deleteProject(id); }
    public void addReport(TimingReport r) {
        if (r == null) throw new IllegalArgumentException("汇报内容不能为空");
        if (!hasText(r.getEmployee())) throw new IllegalArgumentException("提交人不能为空");
        r.setEmployee(r.getEmployee().trim());
        Map<String, Object> submitter = repo.submitterRoles(r.getEmployee());
        if (submitter != null && restrictedSubmitter(submitter)) {
            throw new IllegalArgumentException("登记人岗位为压包员或上架员，不能提交计时登记");
        }
        if (r.getPieceCount() == null || r.getPieceCount().trim().isEmpty()) throw new IllegalArgumentException("件数和单位不能为空");
        if (!repo.isSecondProject(r.getProjectId())) throw new IllegalArgumentException("只能提交二级项目");
        if (hasText(r.getStartTime()) && hasText(r.getEndTime())) {
            r.setHours(calculateEffectiveHours(r.getStartTime(), r.getEndTime()));
        }
        if (r.getHours() == null || r.getHours() <= 0) throw new IllegalArgumentException("时间段无效");
        if (repo.hasOverlap(r.getEmployee(), r.getStartTime(), r.getEndTime())) throw new IllegalArgumentException("该员工已有重叠的登记时间");
        repo.ensureSubmitter(r.getEmployee());
        repo.addReport(r);
    }

    private boolean restrictedSubmitter(Map<String, Object> submitter) {
        return restrictedRole(submitter.get("role"));
    }

    private boolean restrictedRole(Object value) {
        String role = value == null ? "" : String.valueOf(value).trim();
        return "压包员".equals(role) || "上架员".equals(role);
    }
    public List<Map<String, Object>> submitters() { return repo.submitters(); }
    public List<Map<String, Object>> managedSubmitters() { return repo.submitters(true); }

    public void setSubmitterHidden(String name, boolean hidden) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("提交人姓名不能为空");
        if (!repo.setSubmitterHidden(name.trim(), hidden)) throw new IllegalArgumentException("提交人不存在，请刷新名单");
    }

    public void updateSubmitter(String name, String position) {
        updateSubmitter(name, position, null);
    }

    public void updateSubmitter(String name, String position, String group) {
        updateSubmitter(name, position, group, null);
    }

    public void updateSubmitter(String name, String position, String group, String positionType) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("提交人姓名不能为空");
        if (position != null && (position.contains("；") || position.contains(";"))) throw new IllegalArgumentException("一个人只能填写一个岗位");
        repo.ensureSubmitter(name);
        repo.updateSubmitter(name, position, group, positionType);
    }

    /**
     * Calculates the duration of a report and removes the overlap with the
     * daily lunch break (12:00-13:00).  The break is applied once for every
     * calendar day touched by the report, including reports spanning midnight.
     */
    public double calculateEffectiveHours(String startText, String endText) {
        LocalDateTime start = parseDateTime(startText);
        LocalDateTime end = parseDateTime(endText);
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("结束时间必须晚于开始时间");
        }

        long elapsedSeconds = Duration.between(start, end).getSeconds();
        long lunchSeconds = 0;
        LocalDate lastDate = end.toLocalDate();
        for (LocalDate date = start.toLocalDate(); !date.isAfter(lastDate); date = date.plusDays(1)) {
            LocalDateTime lunchStart = date.atTime(12, 0);
            LocalDateTime lunchEnd = date.atTime(13, 0);
            LocalDateTime overlapStart = start.isAfter(lunchStart) ? start : lunchStart;
            LocalDateTime overlapEnd = end.isBefore(lunchEnd) ? end : lunchEnd;
            if (overlapEnd.isAfter(overlapStart)) {
                lunchSeconds += Duration.between(overlapStart, overlapEnd).getSeconds();
            }
        }
        double hours = (elapsedSeconds - lunchSeconds) / 3600d;
        return BigDecimal.valueOf(hours)
            .setScale(1, RoundingMode.HALF_UP)
            .doubleValue();
    }

    private LocalDateTime parseDateTime(String value) {
        if (!hasText(value)) {
            throw new IllegalArgumentException("开始和结束时间不能为空");
        }
        String normalized = value.trim().replace(' ', 'T');
        try {
            return LocalDateTime.parse(normalized);
        } catch (RuntimeException ignored) {
            try {
                return LocalDateTime.parse(normalized, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException("时间格式无效");
            }
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
    public List<Map<String, Object>> summary(String e, String s, String n) { return repo.summary(e, s, n); }
    public List<Map<String, Object>> reports(String e, String s, String n) { return repo.reports(e, s, n); }

    /**
     * Voids a report while retaining it for backend history.  The notification
     * is sent only after the update succeeds; a Feishu outage is handled by
     * the notifier and does not undo the employee's action.
     */
    public void voidReport(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("汇报记录id不能为空");
        }

        Map<String, Object> report = repo.reportForVoid(id);
        if (report == null) {
            throw new IllegalArgumentException("汇报记录不存在");
        }

        Number hours = report.get("hours") instanceof Number
            ? (Number) report.get("hours") : null;
        if (hours != null && hours.doubleValue() <= 0
                && "此条记录已被员工作废".equals(report.get("remark"))) {
            throw new IllegalArgumentException("该汇报记录已作废");
        }

        if (repo.voidReport(id) <= 0) {
            throw new IllegalArgumentException("汇报记录作废失败");
        }
        // 已停用计时汇报作废后的飞书通知，保留原调用便于后续恢复。
        // reportNotifyService.notifyVoided(report);
    }
}
