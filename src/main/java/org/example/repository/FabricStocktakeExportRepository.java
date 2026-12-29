package org.example.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Map;

@Repository
public class FabricStocktakeExportRepository {
    private final JdbcTemplate jdbc;

    public FabricStocktakeExportRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    // 全历史明细一次关联查询，不限制最新任务，不读取体积较大的库存快照 JSON。
    public List<Map<String, Object>> allDetails() {
        return jdbc.queryForList("SELECT CAST(i.id AS CHAR) item_id, CAST(i.task_id AS CHAR) task_id, " +
                "i.fabric_code,i.fabric_name,i.fabric_color,i.fabric_spec,i.expected,i.scanned,i.is_extra," +
                "i.known_code,i.missing_confirmed,i.original_box,i.current_box,i.original_weight," +
                "i.baseline_weight,i.measured_weight,i.difference_weight,i.conflict_note,i.scan_by,i.weigh_by," +
                "i.auto_location_action,i.auto_location_from,i.auto_location_to,i.auto_location_note," +
                "DATE_FORMAT(i.auto_location_time,'%Y-%m-%d %H:%i:%s') auto_location_at," +
                "DATE_FORMAT(i.scan_time,'%Y-%m-%d %H:%i:%s') scanned_at," +
                "DATE_FORMAT(i.weigh_time,'%Y-%m-%d %H:%i:%s') weighed_at," +
                "DATE_FORMAT(i.applied_time,'%Y-%m-%d %H:%i:%s') applied_at," +
                "t.box_code,t.status,t.assignee,t.creator,t.finished_by," +
                "DATE_FORMAT(t.create_time,'%Y-%m-%d %H:%i:%s') created_at," +
                "DATE_FORMAT(t.start_time,'%Y-%m-%d %H:%i:%s') started_at," +
                "DATE_FORMAT(t.end_time,'%Y-%m-%d %H:%i:%s') ended_at " +
                "FROM fl_fabric_stocktake_item i LEFT JOIN fl_fabric_stocktake_task t ON t.id=i.task_id " +
                "ORDER BY i.task_id DESC,i.fabric_code,i.id");
    }
}
