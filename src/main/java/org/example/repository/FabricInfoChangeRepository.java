package org.example.repository;

import org.example.DTO.FabricInfoChangeRequest.Details;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Repository
public class FabricInfoChangeRepository {
    private final JdbcTemplate jdbc;

    public FabricInfoChangeRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> activeMaterial(String code, boolean lock) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT fabric_id,fabric_code,fabric_name,fabric_color,fabric_width,CAST(fabric_weight AS CHAR) fabric_weight,fabric_unit " +
                        "FROM fabric_table WHERE fabric_code=? AND complete=1" + (lock ? " FOR UPDATE" : ""), code);
        if (rows.size() != 1) throw new IllegalArgumentException("面料编码不存在、已停用或存在重复档案");
        return rows.get(0);
    }

    public List<Map<String, Object>> lockActiveMaterials(List<Integer> ids) {
        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
        return jdbc.queryForList("SELECT fabric_id,fabric_code,fabric_name,fabric_color,fabric_width " +
                "FROM fabric_table WHERE fabric_id IN (" + placeholders + ") AND complete=1 " +
                "ORDER BY fabric_id FOR UPDATE", ids.toArray());
    }

    public boolean hasPending(Object fabricId) {
        return !jdbc.queryForList("SELECT id FROM fl_fabric_info_change WHERE pending_fabric_id=?",
                Long.class, fabricId).isEmpty();
    }

    public void create(Map<String, Object> current, Details proposed, String account, String applicant) {
        jdbc.update("INSERT INTO fl_fabric_info_change " +
                        "(fabric_id,fabric_code,old_name,old_color,old_width,new_name,new_color,new_width," +
                        "applicant_account,applicant_name) VALUES (?,?,?,?,?,?,?,?,?,?)",
                current.get("fabric_id"), current.get("fabric_code"), current.get("fabric_name"),
                current.get("fabric_color"), current.get("fabric_width"), proposed.fabricName, proposed.fabricColor,
                proposed.fabricWidth, account, applicant);
    }

    public Map<String, Object> lockRequest(long id) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT * FROM fl_fabric_info_change WHERE id=? FOR UPDATE", id);
        if (rows.isEmpty()) throw new IllegalArgumentException("申请不存在");
        return rows.get(0);
    }

    public void updateMaterial(Map<String, Object> material, Details details) {
        int updated = jdbc.update("UPDATE fabric_table SET fabric_name=?,fabric_color=?,fabric_width=? " +
                        "WHERE fabric_id=? AND fabric_code=? AND complete=1", details.fabricName, details.fabricColor,
                details.fabricWidth, material.get("fabric_id"), material.get("fabric_code"));
        if (updated != 1) throw new IllegalStateException("面料档案更新失败");
    }

    public void review(long id, String status, String account, String reviewer) {
        if (jdbc.update("UPDATE fl_fabric_info_change SET status=?,reviewer_account=?,reviewer_name=?,reviewed_at=NOW() " +
                "WHERE id=? AND status='PENDING'", status, account, reviewer, id) != 1) {
            throw new IllegalStateException("审批结果保存失败");
        }
    }

    public List<Map<String, Object>> list(String code, String status, int page, int size) {
        List<Object> args = new ArrayList<>();
        String where = filters(code, status, args);
        args.add((long) (page - 1) * size);
        args.add(size);
        return jdbc.queryForList("SELECT CAST(id AS CHAR) id,fabric_code,old_name,old_color,old_width," +
                "new_name,new_color,new_width,status,applicant_name,reviewer_name,printed_by," +
                "DATE_FORMAT(submitted_at,'%Y-%m-%d %H:%i:%s') submitted_at," +
                "DATE_FORMAT(reviewed_at,'%Y-%m-%d %H:%i:%s') reviewed_at," +
                "DATE_FORMAT(printed_at,'%Y-%m-%d %H:%i:%s') printed_at " + where +
                " ORDER BY fl_fabric_info_change.id DESC LIMIT ?,?", args.toArray());
    }

    public long count(String code, String status) {
        List<Object> args = new ArrayList<>();
        String where = filters(code, status, args);
        return jdbc.queryForObject("SELECT COUNT(*)" + where, Long.class, args.toArray());
    }

    private String filters(String code, String status, List<Object> args) {
        StringBuilder where = new StringBuilder(" FROM fl_fabric_info_change WHERE 1=1");
        if (!code.isEmpty()) {
            where.append(" AND fabric_code=?");
            args.add(code);
        }
        if (!status.isEmpty()) {
            where.append(" AND status=?");
            args.add(status);
        }
        return where.toString();
    }
}
