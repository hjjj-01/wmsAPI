package org.example.timing.repository;

import org.example.timing.model.TimingProject;
import org.example.timing.model.TimingReport;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class TimingRepository {
    private final JdbcTemplate jdbc;

    public TimingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostConstruct
    public void init() {
        jdbc.execute("create table if not exists timing_project (" +
            "id int auto_increment primary key," +
            "parent_id int not null default 0," +
            "name varchar(120) not null," +
            "positions varchar(500) not null default ''," +
            "level tinyint not null default 1," +
            "deleted tinyint not null default 0," +
            "create_time timestamp default current_timestamp)");
        jdbc.execute("create table if not exists timing_report (" +
            "id int auto_increment primary key," +
            "project_id int not null," +
            "employee varchar(80) not null," +
            "start_time datetime not null," +
            "end_time datetime not null," +
            "hours decimal(10,2) not null," +
            "piece_count varchar(100) not null default ''," +
            "remark varchar(500)," +
            "create_time timestamp default current_timestamp)");
        jdbc.execute("create table if not exists timing_submitter (" +
            "name varchar(80) primary key," +
            "position varchar(500) not null default ''," +
            "`group` varchar(120) not null default '')");

        // Existing installations are upgraded without requiring a migration script.
        addColumnIfMissing("timing_project", "positions", "alter table timing_project add column positions varchar(500) not null default ''");
        addColumnIfMissing("timing_project", "program_class", "alter table timing_project add column program_class varchar(20) not null default '计时项'");
        addColumnIfMissing("timing_report", "piece_count", "alter table timing_report add column piece_count varchar(100) not null default ''");
        addColumnIfMissing("timing_submitter", "group", "alter table timing_submitter add column `group` varchar(120) not null default ''");
        try {
            jdbc.execute("alter table timing_report modify column piece_count varchar(100) not null default ''");
        } catch (Exception ignored) {
            // The column may already have the desired type on older MySQL versions.
        }
    }

    private void addColumnIfMissing(String table, String column, String sql) {
        try {
            jdbc.queryForObject("select " + quoteIdentifier(column) + " from " + table + " limit 1", Object.class);
        } catch (Exception missing) {
            try {
                jdbc.execute(sql);
            } catch (Exception ignored) {
                // Concurrent startup or an already migrated schema is harmless.
            }
        }
    }

    private String quoteIdentifier(String identifier) {
        return "`" + identifier.replace("`", "``") + "`";
    }

    public List<Map<String, Object>> projects() {
        return jdbc.queryForList(
            "select p.id,p.parent_id parentId,p.name,p.positions,p.positions position,p.program_class programClass,p.level " +
                "from timing_project p where p.deleted=0 order by p.level,p.id");
    }

    public int addProject(TimingProject p) {
        int level = p.getLevel() == null ? 1 : p.getLevel();
        int parentId = level == 1 ? 0 : (p.getParentId() == null ? 0 : p.getParentId());
        return jdbc.update(
            "insert into timing_project(parent_id,name,positions,program_class,level) values(?,?,?,?,?)",
            parentId,
            p.getName(),
            projectPositions(p), p.getProgramClass() == null ? "计时项" : p.getProgramClass(),
            level);
    }

    public int updateProject(TimingProject p) {
        int level = p.getLevel() == null ? 1 : p.getLevel();
        int parentId = level == 1 ? 0 : (p.getParentId() == null ? 0 : p.getParentId());
        return jdbc.update(
            "update timing_project set name=?,parent_id=?,positions=?,program_class=?,level=? where id=?",
            p.getName(),
            parentId,
            projectPositions(p),
            p.getProgramClass() == null ? "计时项" : p.getProgramClass(),
            level,
            p.getId());
    }

    private String projectPositions(TimingProject p) {
        String value = p.getPositions();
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
            jdbc.update("insert into timing_submitter(name,position,`group`) values(?,?,?)", normalized, "", "");
        }
    }

    public List<Map<String, Object>> submitters() {
        return jdbc.queryForList("select name,position,`group` as `group` from timing_submitter order by name");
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

    public boolean isSecondProject(Integer id) {
        return jdbc.queryForObject(
            "select count(*) from timing_project where id=? and level=2 and deleted=0",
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
                "select r.employee,s.position submitterPosition,s.`group` submitterGroup," +
                "p.name secondName,pp.name firstName,p.program_class programClass,sum(r.hours) hours," +
                "group_concat(r.piece_count separator '、') pieceCount," +
                "group_concat(r.piece_count separator '、') piece_count," +
                "group_concat(r.remark separator '、') remark " +
                "from timing_report r join timing_project p on p.id=r.project_id " +
                "left join timing_project pp on pp.id=p.parent_id " +
                "left join timing_submitter s on s.name=r.employee where 1=1",
            " group by r.employee,s.position,s.`group`,p.id,p.name,pp.name order by r.employee,pp.name,p.name");
    }

    public List<Map<String, Object>> reports(String employee, String start, String end) {
        return queryReports(
            employee,
            start,
            end,
            "select r.*,r.piece_count pieceCount,s.position submitterPosition,s.`group` submitterGroup," +
                "p.name secondName,pp.name firstName,p.program_class programClass " +
                "from timing_report r join timing_project p on p.id=r.project_id " +
                "left join timing_project pp on pp.id=p.parent_id " +
                "left join timing_submitter s on s.name=r.employee where 1=1",
            " order by r.start_time desc");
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
