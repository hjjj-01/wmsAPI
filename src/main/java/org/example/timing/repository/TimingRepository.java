package org.example.timing.repository;

import org.example.timing.model.TimingProject;
import org.example.timing.model.TimingReport;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class TimingRepository {
    private final JdbcTemplate jdbc;

    public TimingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> projects() {
        return projects(Boolean.TRUE);
    }

    public List<Map<String, Object>> projects(Boolean enabledOnly) {
        StringBuilder sql = new StringBuilder(
            "select p.id,p.parent_id parentId,p.name,"
                + "coalesce(nullif(p.work_stages,''),p.positions) workStages,"
                + "coalesce(nullif(p.work_stages,''),p.positions) positions,"
                + "coalesce(nullif(p.work_stages,''),p.positions) position,"
                + "p.program_class programClass,p.level,p.enabled,"
                + "case when p.level=1 then p.enabled else case when parent.deleted=0 then coalesce(parent.enabled,0) else 0 end end effectiveEnabled "
                + "from timing_project p left join timing_project parent on parent.id=p.parent_id "
                + "where p.deleted=0");
        if (Boolean.TRUE.equals(enabledOnly)) {
            sql.append(" and p.enabled=1 and (p.level=1 or (parent.deleted=0 and parent.enabled=1))");
        } else if (Boolean.FALSE.equals(enabledOnly)) {
            sql.append(" and (p.enabled=0 or (p.level=2 and (parent.deleted<>0 or parent.enabled=0)))");
        }
        sql.append(" order by p.level,p.id");
        return jdbc.queryForList(sql.toString());
    }

    public int addProject(TimingProject p) {
        int level = p.getLevel() == null ? 1 : p.getLevel();
        int parentId = level == 1 ? 0 : (p.getParentId() == null ? 0 : p.getParentId());
        String workStages = projectWorkStages(p);
        return jdbc.update(
            "insert into timing_project(parent_id,name,positions,work_stages,program_class,level,enabled) values(?,?,?,?,?,?,?)",
            parentId,
            p.getName(),
            workStages,
            workStages,
            p.getProgramClass() == null ? "计时项" : p.getProgramClass(),
            level,
            p.getEnabled() == null ? 1 : p.getEnabled());
    }

    public int updateProject(TimingProject p) {
        int level = p.getLevel() == null ? 1 : p.getLevel();
        int parentId = level == 1 ? 0 : (p.getParentId() == null ? 0 : p.getParentId());
        String workStages = projectWorkStages(p);
        return jdbc.update(
            "update timing_project set name=?,parent_id=?,positions=?,work_stages=?,program_class=?,level=?,enabled=? where id=?",
            p.getName(),
            parentId,
            workStages,
            workStages,
            p.getProgramClass() == null ? "计时项" : p.getProgramClass(),
            level,
            p.getEnabled() == null ? 1 : p.getEnabled(),
            p.getId());
    }

    private String projectWorkStages(TimingProject p) {
        String value = p.getWorkStages();
        if (value == null) {
            value = p.getPositions();
        }
        if (value == null) {
            value = p.getPosition();
        }
        return value == null ? "" : value.trim();
    }

    public int deleteProject(Integer id) {
        jdbc.update("update timing_project set deleted=1 where id=? or parent_id=?", id, id);
        return 1;
    }

    public int addReport(TimingReport r) {
        return jdbc.update(
            "insert into timing_report(project_id,employee,start_time,end_time,hours,piece_count,remark) " +
                "values(?,?,?,?,?,?,?)",
            r.getProjectId(),
            r.getEmployee(),
            r.getStartTime(),
            r.getEndTime(),
            r.getHours(),
            r.getPieceCount(),
            r.getRemark());
    }

    /**
     * Returns the small amount of report/project data needed for the void
     * notification.  Keeping this lookup separate means the original report
     * remains available to the backend after its hours are set to zero.
     */
    public Map<String, Object> reportForVoid(Integer id) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "select r.id,r.employee,r.project_id projectId,r.start_time,r.end_time,r.hours,r.remark," +
                "p.name secondName " +
                "from timing_report r left join timing_project p on p.id=r.project_id where r.id=?",
            id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** Marks a report as void without deleting its row. */
    public int voidReport(Integer id) {
        return jdbc.update(
            "update timing_report set hours=0,remark=? where id=?",
            "此条记录已被员工作废",
            id);
    }

    public void ensureSubmitter(String name) {
        if (name == null || name.trim().isEmpty()) {
            return;
        }
        String normalized = name.trim();
        if (jdbc.queryForObject("select count(*) from timing_submitter where name=?", Integer.class, normalized) == 0) {
            jdbc.update("insert into timing_submitter(name,position,position_type,`group`) values(?,?,?,?)", normalized, "", "", "");
        }
    }

    /** Returns the stored role fields for report submitter validation. */
    public Map<String, Object> submitterRoles(String name) {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "select `group` role from timing_submitter where name=?",
            name == null ? "" : name.trim());
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<Map<String, Object>> submitters() {
        return submitters(false);
    }

    public List<Map<String, Object>> submitters(boolean includeHidden) {
        return jdbc.queryForList("select name,position,position_type positionType,`group` as `group`,hidden from timing_submitter"
            + (includeHidden ? "" : " where hidden=0") + " order by name");
    }

    /** Change visibility only; historical reports and submitter metadata remain intact. */
    public boolean setSubmitterHidden(String name, boolean hidden) {
        int updated = jdbc.update("update timing_submitter set hidden=? where name=?", hidden ? 1 : 0, name);
        // Updating to the existing state is also successful (some drivers report zero changed rows).
        return updated > 0 || jdbc.queryForObject(
            "select count(*) from timing_submitter where name=?", Integer.class, name) > 0;
    }

    public int updateSubmitter(String name, String position) {
        return jdbc.update("update timing_submitter set position=? where name=?",
            position == null ? "" : position.trim(), name == null ? "" : name.trim());
    }

    public int updateSubmitter(String name, String position, String group) {
        if (group == null) {
            return updateSubmitter(name, position);
        }
        return jdbc.update("update timing_submitter set position=?,`group`=? where name=?",
            position == null ? "" : position.trim(),
            group == null ? "" : group.trim(),
            name == null ? "" : name.trim());
    }

    public int updateSubmitter(String name, String position, String group, String positionType) {
        if (positionType == null) {
            return updateSubmitter(name, position, group);
        }
        return jdbc.update("update timing_submitter set position=?,position_type=?,`group`=? where name=?",
            position == null ? "" : position.trim(),
            positionType.trim(),
            group == null ? "" : group.trim(),
            name == null ? "" : name.trim());
    }

    public boolean isSecondProject(Integer id) {
        return jdbc.queryForObject(
            "select count(*) from timing_project p left join timing_project parent on parent.id=p.parent_id "
                + "where p.id=? and p.level=2 and p.deleted=0 and p.enabled=1 and parent.deleted=0 and parent.enabled=1",
            Integer.class,
            id) > 0;
    }

    public boolean hasOverlap(String employee, String start, String end) {
        return jdbc.queryForObject(
            // Voided reports are retained for history with hours set to zero,
            // but their original time range must not block a new submission.
            "select count(*) from timing_report where employee=? and hours > 0 and start_time < ? and end_time > ?",
            Integer.class,
            employee,
            end,
            start) > 0;
    }

    public List<Map<String, Object>> summary(String employee, String start, String end) {
        return queryReports(
            employee,
            start,
            end,
                "select r.employee,s.position submitterPosition,s.position_type submitterPositionType,s.`group` submitterGroup," +
                "p.name secondName,pp.name firstName,p.program_class programClass,sum(round(r.hours,1)) hours," +
                "group_concat(r.piece_count separator '、') pieceCount," +
                "group_concat(r.piece_count separator '、') piece_count," +
                "group_concat(r.remark separator '、') remark " +
                "from timing_report r join timing_project p on p.id=r.project_id " +
                "left join timing_project pp on pp.id=p.parent_id " +
                "left join timing_submitter s on s.name=r.employee where 1=1",
            " group by r.employee,s.position,s.position_type,s.`group`,p.id,p.name,pp.name order by r.employee,pp.name,p.name");
    }

    public List<Map<String, Object>> reports(String employee, String start, String end) {
        return queryReports(
            employee,
            start,
            end,
                "select r.*,round(r.hours,1) hours,r.piece_count pieceCount,s.position submitterPosition,s.position_type submitterPositionType,s.`group` submitterGroup," +
                "p.name secondName,pp.name firstName,p.program_class programClass " +
                "from timing_report r join timing_project p on p.id=r.project_id " +
                "left join timing_project pp on pp.id=p.parent_id " +
                "left join timing_submitter s on s.name=r.employee where 1=1",
            " order by r.start_time desc");
    }

    /** Count registrations covering any part of the business day, including overnight work. */
    public List<Map<String, Object>> attendanceRegistrations(String start, String nextDay) {
        return jdbc.queryForList(
            "select trim(employee) employee," +
                "sum(case when trim(coalesce(remark,''))=? then 0 else 1 end) reportCount," +
                "sum(case when trim(coalesce(remark,''))=? then 1 else 0 end) voidedCount " +
                "from timing_report where start_time < ? and end_time > ? group by trim(employee)",
            "此条记录已被员工作废", "此条记录已被员工作废", nextDay, start);
    }

    private List<Map<String, Object>> queryReports(
        String employee,
        String start,
        String end,
        String baseSql,
        String suffix) {
        StringBuilder sql = new StringBuilder(baseSql);
        List<Object> params = new ArrayList<>();
        if (employee != null && !employee.isEmpty()) {
            sql.append(" and r.employee=?");
            params.add(employee);
        }
        if (start != null && !start.isEmpty()) {
            sql.append(" and r.start_time>=?");
            params.add(start);
        }
        if (end != null && !end.isEmpty()) {
            sql.append(" and r.end_time<=?");
            params.add(end);
        }
        sql.append(suffix);
        return jdbc.queryForList(sql.toString(), params.toArray());
    }
}
