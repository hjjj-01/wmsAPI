package org.example.repository;

import org.example.DTO.AccessoryNameChangeRequest.Names;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class AccessoryNameChangeRepository {
    private final JdbcTemplate jdbc;

    public AccessoryNameChangeRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> activeMaterial(String code, boolean lock) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT fl_id, fl_code, fl_name, fl_color, fl_type, fl_all_name, supplier " +
                "FROM fl_detail_table WHERE fl_code=? AND complete=1" + (lock ? " FOR UPDATE" : ""), code);
        if (rows.size() != 1) throw new IllegalArgumentException("辅料档案不存在或已停用");
        return rows.get(0);
    }

    public boolean hasPending(Object materialId) {
        return !jdbc.queryForList("SELECT id FROM fl_accessory_name_change WHERE pending_fl_id=?",
                Long.class, materialId).isEmpty();
    }

    public void create(Map<String, Object> material, Names proposed, String fullName, String account, String applicant) {
        jdbc.update("INSERT INTO fl_accessory_name_change " +
                "(fl_id,fl_code,old_name,old_color,old_spec,old_full_name,new_name,new_color,new_spec,new_full_name," +
                "applicant_account,applicant_name) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                material.get("fl_id"), material.get("fl_code"), material.get("fl_name"), material.get("fl_color"),
                material.get("fl_type"), material.get("fl_all_name"), proposed.flName, proposed.flColor,
                proposed.flType, fullName, account, applicant);
    }

    public Map<String, Object> lockRequest(long id) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT id,fl_id,fl_code,status,old_name,old_color,old_spec,old_full_name," +
                "new_name,new_color,new_spec,new_full_name FROM fl_accessory_name_change WHERE id=? FOR UPDATE", id);
        if (rows.isEmpty()) throw new IllegalArgumentException("申请不存在");
        return rows.get(0);
    }

    public void updateMaterial(Map<String, Object> change) {
        int updated = jdbc.update("UPDATE fl_detail_table SET fl_name=?,fl_color=?,fl_type=?,fl_all_name=? " +
                        "WHERE fl_id=? AND fl_code=? AND complete=1",
                change.get("new_name"), change.get("new_color"), change.get("new_spec"),
                change.get("new_full_name"), change.get("fl_id"), change.get("fl_code"));
        if (updated != 1) throw new IllegalStateException("辅料档案更新失败");
    }

    /** 审批通过前检查同供应商是否已有同名/同颜色/同规格启用档案。 */
    public List<Map<String, Object>> conflictingActiveMaterials(
            String flName, String flColor, String flType, String supplier, String excludeCode) {
        return jdbc.queryForList(
                "SELECT fl_code, fl_all_name FROM fl_detail_table " +
                "WHERE fl_name=? AND fl_color=? AND fl_type=? AND complete=1 " +
                "AND TRIM(COALESCE(supplier,''))=? AND fl_code<>? LIMIT 2",
                flName, flColor, flType, supplier, excludeCode);
    }

    public void review(long id, String status, String account, String reviewer) {
        int updated = jdbc.update("UPDATE fl_accessory_name_change SET status=?,reviewer_account=?," +
                        "reviewer_name=?,reviewed_at=NOW() WHERE id=? AND status='PENDING'",
                status, account, reviewer, id);
        if (updated != 1) throw new IllegalStateException("审批结果保存失败");
    }

    public List<Map<String, Object>> list(String code, String status, int page, int size) {
        List<Object> args = new ArrayList<>();
        String where = filters(code, status, args);
        args.add((long) (page - 1) * size);
        args.add(size);
        return jdbc.queryForList("SELECT CAST(id AS CHAR) id,fl_code,old_name,old_color,old_spec,old_full_name," +
                "new_name,new_color,new_spec,new_full_name,status,applicant_account,applicant_name," +
                "reviewer_account,reviewer_name,DATE_FORMAT(submitted_at,'%Y-%m-%d %H:%i:%s') submitted_at," +
                "DATE_FORMAT(reviewed_at,'%Y-%m-%d %H:%i:%s') reviewed_at,printed_by," +
                "DATE_FORMAT(printed_at,'%Y-%m-%d %H:%i:%s') printed_at " +
                where + " ORDER BY fl_accessory_name_change.id DESC LIMIT ?,?", args.toArray());
    }

    public Long count(String code, String status) {
        List<Object> args = new ArrayList<>();
        return jdbc.queryForObject("SELECT COUNT(*)" + filters(code, status, args), Long.class, args.toArray());
    }

    private String filters(String code, String status, List<Object> args) {
        StringBuilder sql = new StringBuilder(" FROM fl_accessory_name_change WHERE 1=1");
        if (!code.isEmpty()) {
            sql.append(" AND fl_code=?");
            args.add(code);
        }
        if (!status.isEmpty()) {
            sql.append(" AND status=?");
            args.add(status);
        }
        return sql.toString();
    }
}
