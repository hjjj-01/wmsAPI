package org.example.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.example.DTO.FabricLocationStocktakeRequest;
import org.example.model.Fabric;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.*;

@Repository
public class FabricLocationStocktakeRepository {
    private final JdbcTemplate jdbc;
    private final AccessoriesRepository accessories;
    // MySQL Connector/J 的 DATETIME 可能返回 LocalDateTime，独立 mapper 需要显式注册时间模块。
    // 保持原有序列化设置，避免已支持的 Timestamp/null 快照因格式变化被误判为库存变动。
    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
    public FabricLocationStocktakeRepository(JdbcTemplate jdbc, AccessoriesRepository accessories) {
        this.jdbc = jdbc;
        this.accessories = accessories;
    }

    public Map<String,Object> user(String account) {
        List<Map<String,Object>> rows = jdbc.queryForList("SELECT user_id, user_name, nick_name FROM user_table WHERE user_name=? AND user_status=1", account);
        if (rows.size() != 1) throw new IllegalArgumentException("登录用户不存在或已停用");
        return rows.get(0);
    }
    public String assignee(Integer id) {
        List<Map<String,Object>> rows = jdbc.queryForList("SELECT nick_name,user_name FROM user_table WHERE user_id=? AND user_status=1", id);
        if (rows.size() != 1) throw new IllegalArgumentException("请选择有效盘点人");
        return Objects.toString(rows.get(0).get("nick_name"), Objects.toString(rows.get(0).get("user_name")));
    }
    public void create(String box, Integer user, String name, String actor) {
        if (jdbc.queryForList("SELECT storage_code FROM fl_storage_table WHERE storage_code=? FOR UPDATE", box).isEmpty())
            throw new IllegalArgumentException("跺脚架不存在：" + box);
        if (jdbc.queryForList("SELECT box_code FROM fl_fabric_stocktake_location WHERE box_code=? FOR UPDATE", box).isEmpty())
            throw new IllegalArgumentException("请先导入库位，再勾选派单：" + box);
        if (!jdbc.queryForList("SELECT id FROM fl_fabric_stocktake_task WHERE active_box=? FOR UPDATE", box).isEmpty())
            throw new IllegalArgumentException("跺脚架已有未结束的盘点任务：" + box);
        jdbc.update("INSERT INTO fl_fabric_stocktake_task(box_code,active_box,user_id,assignee,creator) VALUES(?,?,?,?,?)", box, box, user, name, actor);
    }
    public boolean importLocation(String box, String actor) {
        if (jdbc.queryForList("SELECT storage_code FROM fl_storage_table WHERE storage_code=? FOR UPDATE", box).isEmpty())
            throw new IllegalArgumentException("库位不存在，请先维护库位关系：" + box);
        if (!jdbc.queryForList("SELECT box_code FROM fl_fabric_stocktake_location WHERE box_code=? FOR UPDATE", box).isEmpty()) return false;
        if (jdbc.update("INSERT INTO fl_fabric_stocktake_location(box_code,imported_by) VALUES(?,?)", box, actor) != 1)
            throw new IllegalStateException("库位导入失败，整批已回滚");
        return true;
    }
    public Map<String,Object> task(long id, boolean lock) {
        List<Map<String,Object>> rows = jdbc.queryForList("SELECT *, DATE_FORMAT(create_time,'%Y-%m-%d %H:%i:%s') created_at, " +
                "DATE_FORMAT(start_time,'%Y-%m-%d %H:%i:%s') started_at, DATE_FORMAT(end_time,'%Y-%m-%d %H:%i:%s') ended_at " +
                "FROM fl_fabric_stocktake_task WHERE id=?" + (lock ? " FOR UPDATE" : ""), id);
        if (rows.size() != 1) throw new IllegalArgumentException("盘点任务不存在");
        return rows.get(0);
    }
    public List<Map<String,Object>> items(long id) {
        return jdbc.queryForList("SELECT *, DATE_FORMAT(scan_time,'%Y-%m-%d %H:%i:%s') scanned_at, " +
                "DATE_FORMAT(weigh_time,'%Y-%m-%d %H:%i:%s') weighed_at, " +
                "DATE_FORMAT(auto_location_time,'%Y-%m-%d %H:%i:%s') auto_location_at FROM fl_fabric_stocktake_item WHERE task_id=? ORDER BY fabric_code", id);
    }
    public List<String> boxCodes(String box) {
        // 当前读及范围锁：最终提交期间不允许库位成员列表出现幻读。
        return jdbc.queryForList("SELECT fabric_code FROM fabric_box_table WHERE fabric_box_code=? AND complete=1 ORDER BY fabric_code FOR UPDATE", String.class, box);
    }

    public static class State {
        public String signature, name, color, spec, box, unit;
        public BigDecimal weight;
        public boolean known;
    }
    public State state(String code) {
        List<Map<String,Object>> fabrics = jdbc.queryForList("SELECT fabric_id,fabric_name,fabric_color,fabric_spec,fabric_weight,fabric_unit,complete,stocktake_number,stocktake_time " +
                "FROM fabric_table WHERE fabric_code=? ORDER BY fabric_id FOR UPDATE", code);
        List<Map<String,Object>> boxes = jdbc.queryForList("SELECT fabric_box_code,complete,create_time FROM fabric_box_table " +
                "WHERE fabric_code=? ORDER BY fabric_box_code,complete,create_time FOR UPDATE", code);
        List<Long> flow = jdbc.queryForList("SELECT fabric_flow_id FROM fabric_flow_table WHERE fabric_code=? ORDER BY fabric_flow_id DESC LIMIT 1 FOR UPDATE", Long.class, code);
        State s = new State();
        s.known = fabrics.size() == 1 && number(fabrics.get(0).get("complete")) == 1;
        if (s.known) {
            Map<String,Object> f = fabrics.get(0);
            s.name = Objects.toString(f.get("fabric_name"), "");
            s.color = Objects.toString(f.get("fabric_color"), "");
            s.spec = Objects.toString(f.get("fabric_spec"), "");
            s.unit = Objects.toString(f.get("fabric_unit"), "");
            try { s.weight = new BigDecimal(Objects.toString(f.get("fabric_weight"), "")); }
            catch (NumberFormatException ignored) { s.weight = null; }
        }
        List<String> locations = new ArrayList<>();
        for (Map<String,Object> b : boxes) if (number(b.get("complete")) == 1) locations.add(Objects.toString(b.get("fabric_box_code"), ""));
        s.box = String.join("、", locations);
        try { s.signature = json.writeValueAsString(Arrays.asList(fabrics, boxes, flow)); }
        catch (JsonProcessingException e) { throw new IllegalStateException("库存快照生成失败", e); }
        return s;
    }
    public void addItem(long id, String code, boolean expected, State s) {
        jdbc.update("INSERT INTO fl_fabric_stocktake_item(task_id,fabric_code,fabric_name,fabric_color,fabric_spec,expected,known_code," +
                "initial_state,baseline_state,original_box,current_box,original_weight,baseline_weight) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id, code, s.name, s.color, s.spec, expected, s.known, s.signature, s.signature, s.box, s.box, s.weight, s.weight);
    }
    public void invalidate(long id, String code, State s) {
        jdbc.update("UPDATE fl_fabric_stocktake_item SET baseline_state=?,baseline_weight=?,current_box=?,known_code=?,fabric_name=?,fabric_color=?,fabric_spec=?," +
                "scanned=0,missing_confirmed=0,measured_weight=NULL,difference_weight=NULL,scan_time=NULL,scan_by=NULL,weigh_time=NULL,weigh_by=NULL," +
                "conflict_note='盘点期间库存发生变化，请重新扫码；未找到的面料请重新确认少货' WHERE task_id=? AND fabric_code=?",
                s.signature, s.weight, s.box, s.known, s.name, s.color, s.spec, id, code);
    }
    public void scan(long id, String code, boolean extra, String actor) {
        jdbc.update("UPDATE fl_fabric_stocktake_item SET scanned=1,is_extra=?,missing_confirmed=0,scan_time=NOW(),scan_by=?,conflict_note=NULL WHERE task_id=? AND fabric_code=?", extra, actor, id, code);
    }
    public void weigh(long id, String code, BigDecimal weight, String actor) {
        jdbc.update("UPDATE fl_fabric_stocktake_item SET measured_weight=?,weigh_time=" + (weight == null ? "NULL" : "NOW()") +
                ",weigh_by=? WHERE task_id=? AND fabric_code=?", weight, weight == null ? null : actor, id, code);
    }
    public void confirmMissing(long id) {
        jdbc.update("UPDATE fl_fabric_stocktake_item SET missing_confirmed=1,conflict_note=NULL WHERE task_id=? AND scanned=0", id);
    }
    public void stage(long id, String status, String actor) {
        String extra = "scanning".equals(status) ? ",start_time=COALESCE(start_time,NOW())" : "";
        if ("completed".equals(status) || "cancelled".equals(status)) extra += ",active_box=NULL,end_time=NOW(),finished_by=?";
        if (extra.contains("finished_by")) jdbc.update("UPDATE fl_fabric_stocktake_task SET status=?,revision=revision+1" + extra + " WHERE id=?", status, actor, id);
        else jdbc.update("UPDATE fl_fabric_stocktake_task SET status=?,revision=revision+1" + extra + " WHERE id=?", status, id);
    }

    /**
     * 在盘点完成事务中修正逐卷库位关系。使用已加锁的库存快照，重量通过原有称重流程独立提交。
     */
    public void adjustLocation(long id, String code, State current, String target, String actor) {
        String from = current.box == null || current.box.trim().isEmpty() ? null : current.box;
        if ((from == null && target == null) || (from != null && from.equalsIgnoreCase(target))) return;
        if (target != null && !current.known)
            throw new IllegalArgumentException("面料档案无效，无法自动上架：" + code);
        if (from != null && from.contains("、"))
            throw new IllegalArgumentException("面料存在多个有效库位关系，无法自动调整：" + code);
        if (target != null && jdbc.queryForList("SELECT storage_code FROM fl_storage_table WHERE storage_code=? FOR UPDATE", target).isEmpty())
            throw new IllegalArgumentException("目标跺脚架不存在：" + target);

        String action;
        int changed;
        String time = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        if (target == null) {
            action = "delist";
            changed = accessories.delistSelectedFabricRack(code, from);
        } else if (from != null) {
            action = "transfer";
            changed = accessories.transferSelectedFabricRack(code, from, target);
        } else {
            action = "shelving";
            // fabric_code 为唯一键。优先恢复已有的下架记录，没有记录时才新增。
            changed = jdbc.update("UPDATE fabric_box_table SET fabric_box_code=?,complete=1 WHERE fabric_code=? " +
                    "AND (complete IS NULL OR complete<>1 OR fabric_box_code IS NULL OR TRIM(fabric_box_code)='')", target, code);
            if (changed == 0) {
                Fabric relation = new Fabric();
                relation.setFabricCode(code);
                relation.setFabricBoxCode(target);
                relation.setCreateOperator(actor);
                relation.setCreateTime(time);
                changed = accessories.insertFabricStorage(relation);
            }
        }
        if (changed != 1) throw new IllegalStateException("面料 " + code + " 自动调整库位失败，整单已回滚");
        List<String> actual = accessories.lockActiveFabricRacks(code);
        boolean correct = target == null ? actual.isEmpty() :
                actual.size() == 1 && target.equalsIgnoreCase(actual.get(0));
        if (!correct) throw new IllegalStateException("面料 " + code + " 库位调整结果异常，整单已回滚");

        Fabric flow = new Fabric();
        flow.setFabricCode(code);
        flow.setOldStorageCode(from);
        flow.setNewStorageCode(target);
        flow.setFabricWeightDiff("0");
        flow.setCreateOperator(actor);
        flow.setCreateTime(time);
        if (accessories.insertFabricFlow(flow, action) != 1)
            throw new IllegalStateException("面料 " + code + " 库位调整流水写入失败，整单已回滚");
        if (jdbc.update("UPDATE fl_fabric_stocktake_item SET auto_location_action=?,auto_location_from=?,auto_location_to=?," +
                        "auto_location_time=NOW(),auto_location_note=NULL WHERE task_id=? AND fabric_code=? AND auto_location_action IS NULL",
                action, from, target, id, code) != 1)
            throw new IllegalStateException("面料 " + code + " 自动调整记录保存失败，整单已回滚");
    }

    public void noteLocationAdjustment(long id, String code, String note) {
        jdbc.update("UPDATE fl_fabric_stocktake_item SET auto_location_note=? WHERE task_id=? AND fabric_code=?", note, id, code);
    }
    public void applyWeight(long id, Map<String,Object> item, State current, String actor) {
        String code = (String) item.get("fabric_code");
        BigDecimal weight = new BigDecimal(item.get("measured_weight").toString());
        BigDecimal diff = writeWeight(code, weight, current, actor);
        jdbc.update("UPDATE fl_fabric_stocktake_item SET difference_weight=?,applied_time=NOW() WHERE task_id=? AND fabric_code=?", diff, id, code);
    }
    public BigDecimal writeWeight(String code, BigDecimal weight, State current, String actor) {
        BigDecimal diff = weight.subtract(current.weight);
        int updated = jdbc.update("UPDATE fabric_table SET fabric_weight=?,stocktake_number=?,stocktake_time=NOW() WHERE fabric_code=? AND complete=1",
                weight, weight, code);
        // 同值更新可能返回0；读回验证写入精度，数据库截断/舍入时整单回滚。
        List<BigDecimal> actual = jdbc.query("SELECT fabric_weight,stocktake_number FROM fabric_table WHERE fabric_code=? AND complete=1 FOR UPDATE",
                new Object[]{code}, (rs,n) -> {
                    BigDecimal ref = rs.getBigDecimal("stocktake_number");
                    if (ref == null || ref.compareTo(weight) != 0) throw new IllegalStateException("盘点字段精度不足，请检查数据库字段");
                    return rs.getBigDecimal("fabric_weight");
                });
        if (updated > 1 || actual.size() != 1 || actual.get(0) == null || weight.compareTo(actual.get(0)) != 0)
            throw new IllegalStateException("面料重量写入失败或字段精度不足，整单已回滚");
        if (diff.signum() != 0) {
            if (jdbc.update("INSERT INTO fabric_flow_table(fabric_code,old_storage_code,new_storage_code,operator_weight,create_operator,create_time,`type`) " +
                    "VALUES(?,?,?,?,?,NOW(),'stocktake')", code, emptyNull(current.box), emptyNull(current.box), diff, actor) != 1)
                throw new IllegalStateException("盘点流水写入失败，整单已回滚");
            BigDecimal stored = jdbc.queryForObject("SELECT operator_weight FROM fabric_flow_table WHERE fabric_code=? ORDER BY fabric_flow_id DESC LIMIT 1 FOR UPDATE", BigDecimal.class, code);
            if (stored == null || stored.compareTo(diff) != 0) throw new IllegalStateException("流水差值字段精度不足，整单已回滚");
        }
        return diff;
    }
    public Map<String,Object> list(FabricLocationStocktakeRequest r, int userId) {
        // 后台每个已导入库位一行，展示最近一次盘点；PDA也只接收最近一次分配。
        String from = r.mine ? " FROM fl_fabric_stocktake_task t" :
                " FROM fl_fabric_stocktake_location l LEFT JOIN fl_fabric_stocktake_task t ON t.id=" +
                "(SELECT MAX(h.id) FROM fl_fabric_stocktake_task h WHERE h.box_code=l.box_code)";
        String boxColumn = r.mine ? "t.box_code" : "l.box_code";
        String statusColumn = r.mine ? "t.status" : "CASE WHEN t.id IS NULL OR t.status='cancelled' THEN 'pending' ELSE t.status END";
        String where = " WHERE 1=1";
        List<Object> args = new ArrayList<>();
        if (r.mine) {
            where += " AND t.user_id=? AND t.status<>'cancelled' AND t.id=(SELECT MAX(h.id) FROM fl_fabric_stocktake_task h WHERE h.box_code=t.box_code)";
            args.add(userId);
        }
        if (r.boxCode != null && !r.boxCode.trim().isEmpty()) { where += " AND " + boxColumn + " LIKE ?"; args.add("%" + r.boxCode.trim() + "%"); }
        if (r.status != null && !r.status.isEmpty()) { where += " AND (" + statusColumn + ")=?"; args.add(r.status); }
        String extra = "EXISTS(SELECT 1 FROM fl_fabric_stocktake_item i WHERE i.task_id=t.id AND t.status<>'cancelled' AND i.is_extra=1 AND i.scanned=1)";
        String missing = "EXISTS(SELECT 1 FROM fl_fabric_stocktake_item i WHERE i.task_id=t.id AND t.status<>'cancelled' AND i.missing_confirmed=1)";
        String weight = "EXISTS(SELECT 1 FROM fl_fabric_stocktake_item i WHERE i.task_id=t.id AND t.status<>'cancelled' AND i.difference_weight<>0)";
        String invalid = "EXISTS(SELECT 1 FROM fl_fabric_stocktake_item i WHERE i.task_id=t.id AND t.status<>'cancelled' AND i.scanned=1 AND i.known_code=0)";
        String adjusted = "EXISTS(SELECT 1 FROM fl_fabric_stocktake_item i WHERE i.task_id=t.id AND i.auto_location_action IS NOT NULL)";
        if ("extra".equals(r.exception)) where += " AND " + extra;
        else if ("missing".equals(r.exception)) where += " AND " + missing;
        else if ("weight".equals(r.exception)) where += " AND " + weight;
        else if ("invalid".equals(r.exception)) where += " AND " + invalid;
        else if ("any".equals(r.exception)) where += " AND (" + extra + " OR " + missing + " OR " + weight + " OR " + invalid + ")";
        Long total = jdbc.queryForObject("SELECT COUNT(*)" + from + where, args.toArray(), Long.class);
        args.add((r.pageNum-1)*r.pageSize); args.add(r.pageSize);
        String fields = r.mine ? "t.*," : "t.id,t.revision,CASE WHEN t.status='cancelled' THEN NULL ELSE t.creator END creator,t.finished_by,l.box_code," + statusColumn + " status," +
                "CASE WHEN t.status='cancelled' THEN NULL ELSE t.assignee END assignee," +
                "l.imported_by,DATE_FORMAT(l.imported_at,'%Y-%m-%d %H:%i:%s') imported_at,";
        List<Map<String,Object>> rows = jdbc.queryForList("SELECT " + fields + "CASE WHEN t.status='cancelled' THEN NULL ELSE DATE_FORMAT(t.create_time,'%Y-%m-%d %H:%i:%s') END created_at," +
                "CASE WHEN t.status='cancelled' THEN NULL ELSE DATE_FORMAT(t.end_time,'%Y-%m-%d %H:%i:%s') END ended_at," + extra + " has_extra," + missing + " has_missing," + weight + " has_weight_difference," + invalid + " has_invalid_code," + adjusted + " auto_location_changed " +
                from + where + " ORDER BY " + (r.mine ? "t.id DESC" : "l.imported_at DESC,l.box_code") + " LIMIT ?,?", args.toArray());
        Map<String,Object> result = new LinkedHashMap<>(); result.put("rows",rows); result.put("total",total); return result;
    }
    public static int number(Object v) { return v == null ? 0 : v instanceof Boolean ? ((Boolean)v ? 1 : 0) : Integer.parseInt(v.toString()); }
    private String emptyNull(String v) { return v == null || v.isEmpty() ? null : v; }
}
