package org.example.repository;

import org.example.DTO.FabricMaterialStocktakeRequest;
import org.example.repository.FabricLocationStocktakeRepository.State;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.*;

@Repository
public class FabricMaterialStocktakeRepository {
    private static final String IN_STORAGE = "f.complete=1 AND f.fabric_code IS NOT NULL AND TRIM(f.fabric_code)<>'' " +
            "AND EXISTS(SELECT 1 FROM fabric_box_table b WHERE b.fabric_code=f.fabric_code " +
            "AND b.complete=1 AND b.fabric_box_code IS NOT NULL AND TRIM(b.fabric_box_code)<>'')";
    private final JdbcTemplate jdbc;
    private final FabricLocationStocktakeRepository inventory;

    public FabricMaterialStocktakeRepository(JdbcTemplate jdbc, FabricLocationStocktakeRepository inventory) {
        this.jdbc = jdbc;
        this.inventory = inventory;
    }

    public Map<String, Object> list(FabricMaterialStocktakeRequest r, int userId) {
        String from = r.mine ? " FROM fl_fabric_material_stocktake_task t" :
                " FROM (SELECT f.fabric_name,COUNT(DISTINCT f.fabric_code) inventory_count FROM fabric_table f WHERE " +
                        IN_STORAGE + " AND f.fabric_name IS NOT NULL AND TRIM(f.fabric_name)<>'' GROUP BY f.fabric_name) m " +
                        "LEFT JOIN fl_fabric_material_stocktake_task t ON t.id=(SELECT MAX(h.id) " +
                        "FROM fl_fabric_material_stocktake_task h WHERE h.fabric_name=m.fabric_name)";
        String name = r.mine ? "t.fabric_name" : "m.fabric_name";
        String status = r.mine ? "t.status" : "CASE WHEN t.id IS NULL OR t.status='cancelled' THEN 'pending' ELSE t.status END";
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (r.mine) {
            where.append(" AND t.user_id=? AND t.status<>'cancelled' AND t.id=(SELECT MAX(h.id) FROM fl_fabric_material_stocktake_task h WHERE h.fabric_name=t.fabric_name)");
            args.add(userId);
        }
        if (r.fabricName != null && !r.fabricName.trim().isEmpty()) {
            where.append(" AND ").append(name).append(" LIKE ?");
            args.add("%" + r.fabricName.trim() + "%");
        }
        if ("scanning".equals(r.status)) {
            // 盘点中包含此前已进入第二轮的历史未完成任务。
            where.append(" AND t.status IN ('scanning','weighing')");
        } else if (r.status != null && !r.status.isEmpty()) {
            where.append(" AND (").append(status).append(")=?");
            args.add(r.status);
        }
        String missing = "EXISTS(SELECT 1 FROM fl_fabric_material_stocktake_item i WHERE i.task_id=t.id AND t.status<>'cancelled' AND i.missing_confirmed=1)";
        String difference = "EXISTS(SELECT 1 FROM fl_fabric_material_stocktake_item i WHERE i.task_id=t.id AND t.status<>'cancelled' AND i.difference_weight<>0)";
        String invalid = "EXISTS(SELECT 1 FROM fl_fabric_material_stocktake_item i WHERE i.task_id=t.id AND t.status<>'cancelled' AND i.known_code=0)";
        if ("missing".equals(r.exception)) where.append(" AND ").append(missing);
        else if ("weight".equals(r.exception)) where.append(" AND ").append(difference);
        else if ("invalid".equals(r.exception)) where.append(" AND ").append(invalid);
        else if ("any".equals(r.exception)) where.append(" AND (").append(missing).append(" OR ").append(difference).append(" OR ").append(invalid).append(")");

        Long total = jdbc.queryForObject("SELECT COUNT(*)" + from + where, args.toArray(), Long.class);
        args.add((r.pageNum - 1) * r.pageSize);
        args.add(r.pageSize);
        String fields = "t.id,t.revision," + name + " fabric_name," + status + " status," +
                "CASE WHEN t.status='cancelled' THEN NULL ELSE t.assignee END assignee," +
                "CASE WHEN t.status='cancelled' THEN NULL ELSE t.creator END creator," +
                "CASE WHEN t.status='cancelled' THEN NULL ELSE DATE_FORMAT(t.create_time,'%Y-%m-%d %H:%i:%s') END created_at," +
                "CASE WHEN t.status='cancelled' THEN NULL ELSE DATE_FORMAT(t.end_time,'%Y-%m-%d %H:%i:%s') END ended_at," +
                "(SELECT COUNT(*) FROM fl_fabric_material_stocktake_item i WHERE i.task_id=t.id) item_count," +
                "(SELECT COUNT(*) FROM fl_fabric_material_stocktake_item i WHERE i.task_id=t.id AND i.scanned=1) scanned_count," +
                "(SELECT COUNT(*) FROM fl_fabric_material_stocktake_item i WHERE i.task_id=t.id AND i.measured_weight IS NOT NULL) weighed_count," +
                missing + " has_missing," + difference + " has_weight_difference," + invalid + " has_invalid_code";
        if (!r.mine) fields += ",m.inventory_count";
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT " + fields + from + where +
                " ORDER BY " + (r.mine ? "t.id DESC" : "m.fabric_name") + " LIMIT ?,?", args.toArray());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rows", rows);
        result.put("total", total);
        return result;
    }

    public List<String> currentCodes(String name) {
        // 当前读锁定符合名称的面料行及在架关系，随后逐码保存和核验快照。
        return jdbc.queryForList("SELECT f.fabric_code FROM fabric_table f JOIN fabric_box_table b " +
                "ON b.fabric_code=f.fabric_code AND b.complete=1 AND TRIM(b.fabric_box_code)<>'' " +
                "WHERE f.fabric_name=? AND f.complete=1 AND TRIM(f.fabric_code)<>'' ORDER BY f.fabric_code FOR UPDATE",
                String.class, name);
    }

    public boolean isCurrent(String name, String code) {
        return !jdbc.queryForList("SELECT f.fabric_code FROM fabric_table f JOIN fabric_box_table b " +
                "ON b.fabric_code=f.fabric_code AND b.complete=1 AND TRIM(b.fabric_box_code)<>'' " +
                "WHERE f.fabric_name=? AND f.fabric_code=? AND f.complete=1 FOR UPDATE", String.class, name, code).isEmpty();
    }

    public void create(String name, int userId, String assignee, String actor) {
        if (currentCodes(name).isEmpty()) throw new IllegalArgumentException("该面料已无在架库存：" + name);
        if (!jdbc.queryForList("SELECT id FROM fl_fabric_material_stocktake_task WHERE active_name=? FOR UPDATE", name).isEmpty())
            throw new IllegalArgumentException("该面料已有进行中的盘点任务：" + name);
        jdbc.update("INSERT INTO fl_fabric_material_stocktake_task(fabric_name,active_name,user_id,assignee,creator) VALUES(?,?,?,?,?)",
                name, name, userId, assignee, actor);
    }

    public Map<String, Object> task(long id, boolean lock) {
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT *,DATE_FORMAT(create_time,'%Y-%m-%d %H:%i:%s') created_at," +
                "DATE_FORMAT(start_time,'%Y-%m-%d %H:%i:%s') started_at,DATE_FORMAT(end_time,'%Y-%m-%d %H:%i:%s') ended_at " +
                "FROM fl_fabric_material_stocktake_task WHERE id=?" + (lock ? " FOR UPDATE" : ""), id);
        if (rows.size() != 1) throw new IllegalArgumentException("面料盘点任务不存在");
        return rows.get(0);
    }

    public List<Map<String, Object>> items(long id) {
        return jdbc.queryForList("SELECT *,DATE_FORMAT(scan_time,'%Y-%m-%d %H:%i:%s') scanned_at," +
                "DATE_FORMAT(weigh_time,'%Y-%m-%d %H:%i:%s') weighed_at FROM fl_fabric_material_stocktake_item " +
                "WHERE task_id=? ORDER BY current_box,fabric_code", id);
    }

    public List<Map<String, Object>> completedDetails() {
        // 每种面料先确定最新任务，再筛选已完成且有明细的任务。
        return jdbc.queryForList("SELECT CAST(t.id AS CHAR) task_id,CAST(i.id AS CHAR) item_id," +
                "t.fabric_name task_fabric_name,t.status,t.assignee,t.creator,t.finished_by," +
                "DATE_FORMAT(t.create_time,'%Y-%m-%d %H:%i:%s') created_at," +
                "DATE_FORMAT(t.start_time,'%Y-%m-%d %H:%i:%s') started_at," +
                "DATE_FORMAT(t.end_time,'%Y-%m-%d %H:%i:%s') ended_at," +
                "i.fabric_code,i.fabric_name,i.fabric_color,i.fabric_spec,i.fabric_unit," +
                "i.expected,i.scanned,i.is_extra,i.known_code,i.missing_confirmed,i.original_box,i.current_box," +
                "i.original_weight,i.baseline_weight,i.measured_weight,i.difference_weight,i.conflict_note,i.scan_by,i.weigh_by," +
                "DATE_FORMAT(i.scan_time,'%Y-%m-%d %H:%i:%s') scanned_at," +
                "DATE_FORMAT(i.weigh_time,'%Y-%m-%d %H:%i:%s') weighed_at," +
                "DATE_FORMAT(i.applied_time,'%Y-%m-%d %H:%i:%s') applied_at " +
                "FROM fl_fabric_material_stocktake_task t INNER JOIN fl_fabric_material_stocktake_item i ON i.task_id=t.id " +
                "WHERE t.status='completed' AND t.id=(SELECT MAX(h.id) FROM fl_fabric_material_stocktake_task h " +
                "WHERE h.fabric_name=t.fabric_name) ORDER BY t.id DESC,i.fabric_code,i.id");
    }

    public void addItem(long id, String code, boolean expected, State s) {
        jdbc.update("INSERT INTO fl_fabric_material_stocktake_item(task_id,fabric_code,fabric_name,fabric_color,fabric_spec,fabric_unit," +
                        "expected,known_code,initial_state,baseline_state,original_box,current_box,original_weight,baseline_weight) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id, code, s.name, s.color, s.spec, s.unit, expected, s.known, s.signature, s.signature, s.box, s.box, s.weight, s.weight);
    }

    public void invalidate(long id, String code, State s) {
        jdbc.update("UPDATE fl_fabric_material_stocktake_item SET baseline_state=?,baseline_weight=?,current_box=?,known_code=?," +
                        "fabric_name=?,fabric_color=?,fabric_spec=?,fabric_unit=?,scanned=0,missing_confirmed=0,measured_weight=NULL," +
                        "difference_weight=NULL,scan_time=NULL,scan_by=NULL,weigh_time=NULL,weigh_by=NULL," +
                        "conflict_note='盘点期间库存发生变化，请重新核验' WHERE task_id=? AND fabric_code=?",
                s.signature, s.weight, s.box, s.known, s.name, s.color, s.spec, s.unit, id, code);
    }

    public void scan(long id, String code, boolean extra, String actor) {
        jdbc.update("UPDATE fl_fabric_material_stocktake_item SET scanned=1,is_extra=?,missing_confirmed=0,scan_time=NOW()," +
                "scan_by=?,conflict_note=NULL WHERE task_id=? AND fabric_code=?", extra, actor, id, code);
    }

    public void weigh(long id, String code, BigDecimal weight, String actor) {
        jdbc.update("UPDATE fl_fabric_material_stocktake_item SET measured_weight=?,weigh_time=" + (weight == null ? "NULL" : "NOW()") +
                ",weigh_by=? WHERE task_id=? AND fabric_code=?", weight, weight == null ? null : actor, id, code);
    }

    public void confirmMissing(long id) {
        jdbc.update("UPDATE fl_fabric_material_stocktake_item SET missing_confirmed=1,conflict_note=NULL WHERE task_id=? AND scanned=0", id);
    }

    public void stage(long id, String status, String actor) {
        if ("completed".equals(status) || "cancelled".equals(status)) {
            jdbc.update("UPDATE fl_fabric_material_stocktake_task SET status=?,revision=revision+1,active_name=NULL,end_time=NOW(),finished_by=? WHERE id=?",
                    status, actor, id);
        } else {
            String start = "scanning".equals(status) ? ",start_time=COALESCE(start_time,NOW())" : "";
            jdbc.update("UPDATE fl_fabric_material_stocktake_task SET status=?,revision=revision+1" + start + " WHERE id=?", status, id);
        }
    }

    public void applyWeight(long id, Map<String, Object> item, State current, String actor) {
        String code = item.get("fabric_code").toString();
        BigDecimal difference = inventory.writeWeight(code, new BigDecimal(item.get("measured_weight").toString()), current, actor);
        jdbc.update("UPDATE fl_fabric_material_stocktake_item SET difference_weight=?,applied_time=NOW() WHERE task_id=? AND fabric_code=?",
                difference, id, code);
    }
}
