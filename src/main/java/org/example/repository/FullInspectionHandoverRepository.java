package org.example.repository;

import org.example.model.FullInspectionHandover;
import org.example.model.FullInspectionHandoverItem;
import org.example.model.FullInspectionHandoverRegister;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class FullInspectionHandoverRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ==================== 交接单主表 ====================

    public Integer addHandover(FullInspectionHandover h) {
        String sql = "INSERT INTO full_inspection_handover (handover_no, status, total_count, completed_count, create_time, update_time, deleted) VALUES (?,?,?,?,?,?,0)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, h.getHandoverNo());
            ps.setInt(2, h.getStatus() != null ? h.getStatus() : 0);
            ps.setInt(3, h.getTotalCount() != null ? h.getTotalCount() : 0);
            ps.setInt(4, 0);
            ps.setString(5, h.getCreateTime());
            ps.setString(6, h.getCreateTime());
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().intValue();
    }

    public Map<String, Object> listHandover(FullInspectionHandover h, int offset) {
        String baseFields = "h.id, h.handover_no, h.status, h.total_count, h.completed_count, h.create_time, h.update_time";
        String stageFields = ", EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='before_repair' AND r.deleted=0) as has_before_repair"
            + ", EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='after_repair' AND r.deleted=0) as has_after_repair"
            + ", EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='taken_away' AND r.deleted=0) as has_taken_away"
            + ", (h.completed_count > 0 AND h.completed_count >= h.total_count) as repair_completed";

        StringBuilder sql = new StringBuilder("SELECT " + baseFields + stageFields + " FROM full_inspection_handover h WHERE h.deleted=0");
        StringBuilder countSql = new StringBuilder("SELECT count(*) FROM full_inspection_handover h WHERE h.deleted=0");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if (h.getHandoverNo() != null && !h.getHandoverNo().isEmpty()) {
            sql.append(" AND h.handover_no LIKE concat('%',?,'%')");
            countSql.append(" AND h.handover_no LIKE concat('%',?,'%')");
            params.add(h.getHandoverNo());
            countParams.add(h.getHandoverNo());
        }
        if (h.getStatus() != null) {
            // status 现表示阶段: 0=待登记 1=全检前已登记 2=全检已完成 3=全检后已登记 4=已取走
            int s = h.getStatus();
            if (s == 0) {
                sql.append(" AND NOT EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='before_repair' AND r.deleted=0)");
                countSql.append(" AND NOT EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='before_repair' AND r.deleted=0)");
            } else if (s == 1) {
                sql.append(" AND EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='before_repair' AND r.deleted=0)");
                sql.append(" AND (h.completed_count = 0 OR h.completed_count < h.total_count)");
                countSql.append(" AND EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='before_repair' AND r.deleted=0)");
                countSql.append(" AND (h.completed_count = 0 OR h.completed_count < h.total_count)");
            } else if (s == 2) {
                sql.append(" AND h.completed_count > 0 AND h.completed_count >= h.total_count");
                sql.append(" AND NOT EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='after_repair' AND r.deleted=0)");
                countSql.append(" AND h.completed_count > 0 AND h.completed_count >= h.total_count");
                countSql.append(" AND NOT EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='after_repair' AND r.deleted=0)");
            } else if (s == 3) {
                sql.append(" AND EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='after_repair' AND r.deleted=0)");
                sql.append(" AND NOT EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='taken_away' AND r.deleted=0)");
                countSql.append(" AND EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='after_repair' AND r.deleted=0)");
                countSql.append(" AND NOT EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='taken_away' AND r.deleted=0)");
            } else if (s == 4) {
                sql.append(" AND EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='taken_away' AND r.deleted=0)");
                countSql.append(" AND EXISTS(SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='taken_away' AND r.deleted=0)");
            }
        }

        sql.append(" ORDER BY h.id DESC LIMIT ?,?");
        params.add(offset);
        params.add(h.getPageSize());

        int total = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        Map<String, Object> result = new HashMap<>();
        result.put("total", total);
        result.put("list", list);
        return result;
    }

    public Map<String, Object> getHandoverDetail(Integer handoverId) {
        Map<String, Object> detail = jdbcTemplate.queryForMap(
            "SELECT * FROM full_inspection_handover WHERE id=? AND deleted=0", handoverId);
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
            "SELECT * FROM full_inspection_handover_item WHERE handover_id=? AND deleted=0 ORDER BY id ASC", handoverId);
        List<Map<String, Object>> registers = jdbcTemplate.queryForList(
            "SELECT * FROM full_inspection_handover_register WHERE handover_id=? AND deleted=0 ORDER BY id ASC", handoverId);
        detail.put("items", items);
        detail.put("registers", registers);
        detail.put("stageStatus", getStageStatus(handoverId));
        return detail;
    }

    public int updateHandoverStatus(Integer handoverId, Integer status, String updateTime) {
        String sql = "UPDATE full_inspection_handover SET status=?, update_time=? WHERE id=?";
        return jdbcTemplate.update(sql, status, updateTime, handoverId);
    }

    public int incrementCompletedCount(Integer handoverId, String updateTime) {
        String sql = "UPDATE full_inspection_handover SET completed_count=completed_count+1, update_time=? WHERE id=?";
        return jdbcTemplate.update(sql, updateTime, handoverId);
    }

    public int deleteHandover(Integer handoverId) {
        String sql = "UPDATE full_inspection_handover SET deleted=1 WHERE id=?";
        jdbcTemplate.update("UPDATE full_inspection_handover_item SET deleted=1 WHERE handover_id=?", handoverId);
        jdbcTemplate.update("UPDATE full_inspection_handover_register SET deleted=1 WHERE handover_id=?", handoverId);
        return jdbcTemplate.update(sql, handoverId);
    }

    public String generateHandoverNo() {
        String today = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "JH" + today;
        String sql = "SELECT handover_no FROM full_inspection_handover WHERE handover_no LIKE ? ORDER BY id DESC LIMIT 1";
        List<String> list = jdbcTemplate.query(sql, new Object[]{prefix + "%"}, (rs, rowNum) -> rs.getString("handover_no"));
        if (list.isEmpty()) {
            return prefix + "0001";
        }
        String lastNo = list.get(0);
        try {
            int seq = Integer.parseInt(lastNo.substring(prefix.length())) + 1;
            return prefix + String.format("%04d", seq);
        } catch (NumberFormatException e) {
            return prefix + "0001";
        }
    }

    // ==================== 入库单明细 ====================

    public int addHandoverItem(FullInspectionHandoverItem item) {
        String sql = "INSERT INTO full_inspection_handover_item (handover_id, handover_no, storage_no, piece_count, style_no, other_info, status, create_time, deleted) VALUES (?,?,?,?,?,?,0,?,0)";
        return jdbcTemplate.update(sql,
            item.getHandoverId(), item.getHandoverNo(), item.getStorageNo(),
            item.getPieceCount(), item.getStyleNo(), item.getOtherInfo(), item.getCreateTime());
    }

    public int updateHandoverItem(FullInspectionHandoverItem item) {
        String sql = "UPDATE full_inspection_handover_item SET storage_no=?, piece_count=?, style_no=?, other_info=? WHERE id=? AND handover_id=?";
        return jdbcTemplate.update(sql,
            item.getStorageNo(), item.getPieceCount(), item.getStyleNo(), item.getOtherInfo(),
            item.getId(), item.getHandoverId());
    }

    public int deleteHandoverItem(Integer itemId) {
        String sql = "UPDATE full_inspection_handover_item SET deleted=1 WHERE id=?";
        return jdbcTemplate.update(sql, itemId);
    }

    public int completeHandoverItem(Integer itemId, String completeTime, String operator) {
        String sql = "UPDATE full_inspection_handover_item SET status=1, complete_time=?, complete_operator=? WHERE id=? AND status=0";
        return jdbcTemplate.update(sql, completeTime, operator, itemId);
    }

    public int getCompletedItemCount(Integer handoverId) {
        String sql = "SELECT count(*) FROM full_inspection_handover_item WHERE handover_id=? AND status=1 AND deleted=0";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, handoverId);
        return count != null ? count : 0;
    }

    public int getTotalItemCount(Integer handoverId) {
        String sql = "SELECT count(*) FROM full_inspection_handover_item WHERE handover_id=? AND deleted=0";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, handoverId);
        return count != null ? count : 0;
    }

    // ==================== 环节登记 ====================

    public int addRegister(FullInspectionHandoverRegister r) {
        String sql = "INSERT INTO full_inspection_handover_register (handover_id, handover_no, stage, location, photos, register_time, operator, create_time, deleted) VALUES (?,?,?,?,?,?,?,?,0)";
        return jdbcTemplate.update(sql,
            r.getHandoverId(), r.getHandoverNo(), r.getStage(), r.getLocation(),
            r.getPhotos(), r.getRegisterTime(), r.getOperator(), r.getCreateTime());
    }

    public List<Map<String, Object>> getRegistersByHandoverId(Integer handoverId) {
        String sql = "SELECT * FROM full_inspection_handover_register WHERE handover_id=? AND deleted=0 ORDER BY id ASC";
        return jdbcTemplate.queryForList(sql, handoverId);
    }

    /**
     * 检查某个环节是否已登记
     */
    public boolean hasStageRegister(Integer handoverId, String stage) {
        String sql = "SELECT count(*) FROM full_inspection_handover_register WHERE handover_id=? AND stage=? AND deleted=0";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, handoverId, stage);
        return count != null && count > 0;
    }

    /**
     * 获取交接单的环节状态
     */
    public Map<String, Boolean> getStageStatus(Integer handoverId) {
        Map<String, Boolean> status = new HashMap<>();
        status.put("beforeRepair", hasStageRegister(handoverId, "before_repair"));
        status.put("afterRepair", hasStageRegister(handoverId, "after_repair"));
        status.put("takenAway", hasStageRegister(handoverId, "taken_away"));
        // 全检是否完成（所有入库单都已完成）
        int completed = getCompletedItemCount(handoverId);
        int total = getTotalItemCount(handoverId);
        status.put("repairCompleted", total > 0 && completed >= total);
        return status;
    }

    // ==================== 扫描查询 ====================

    public Map<String, Object> getHandoverByNo(String handoverNo) {
        List<Map<String, Object>> list = jdbcTemplate.queryForList(
            "SELECT * FROM full_inspection_handover WHERE handover_no=? AND deleted=0", handoverNo);
        if (list.isEmpty()) return null;
        Map<String, Object> handover = list.get(0);
        Integer handoverId = (Integer) handover.get("id");
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
            "SELECT * FROM full_inspection_handover_item WHERE handover_id=? AND deleted=0 ORDER BY id ASC", handoverId);
        handover.put("items", items);
        handover.put("stageStatus", getStageStatus(handoverId));
        return handover;
    }

    // ==================== 卡住交接单查询（定时任务用） ====================

    /**
     * 查询昨天有活动但未完成的交接单，返回 [{handover_no, stuckType, currentStage, nextStage}]
     * stuckType: 1=已全检前未作业  2=已作业未全检后  3=已全检后未取走
     */
    public List<Map<String, Object>> findStuckHandovers(String yesterday) {
        List<Map<String, Object>> result = new ArrayList<>();

        // 情况1: 已登记全检前，但没有开始作业（completed_count=0）
        String sql1 = "SELECT h.handover_no FROM full_inspection_handover h " +
            "INNER JOIN full_inspection_handover_register r ON r.handover_id=h.id AND r.stage='before_repair' AND r.deleted=0 " +
            "WHERE h.deleted=0 AND h.completed_count=0 " +
            "AND r.register_time LIKE ?";
        for (Map<String, Object> row : jdbcTemplate.queryForList(sql1, yesterday + "%")) {
            Map<String, Object> m = new HashMap<>();
            m.put("handover_no", row.get("handover_no"));
            m.put("stuckType", 1);
            m.put("currentStage", "全检前已登记");
            m.put("nextStage", "待全检作业");
            result.add(m);
        }

        // 情况2: 全检作业已完成，但没有登记全检后
        String sql2 = "SELECT h.handover_no FROM full_inspection_handover h " +
            "WHERE h.deleted=0 AND h.completed_count>0 AND h.completed_count>=h.total_count " +
            "AND NOT EXISTS (SELECT 1 FROM full_inspection_handover_register r WHERE r.handover_id=h.id AND r.stage='after_repair' AND r.deleted=0) " +
            "AND h.update_time LIKE ?";
        for (Map<String, Object> row : jdbcTemplate.queryForList(sql2, yesterday + "%")) {
            Map<String, Object> m = new HashMap<>();
            m.put("handover_no", row.get("handover_no"));
            m.put("stuckType", 2);
            m.put("currentStage", "全检作业已完成");
            m.put("nextStage", "待登记全检后");
            result.add(m);
        }

        // 情况3: 已登记全检后，但没有取走
        String sql3 = "SELECT h.handover_no FROM full_inspection_handover h " +
            "INNER JOIN full_inspection_handover_register r ON r.handover_id=h.id AND r.stage='after_repair' AND r.deleted=0 " +
            "WHERE h.deleted=0 " +
            "AND NOT EXISTS (SELECT 1 FROM full_inspection_handover_register r2 WHERE r2.handover_id=h.id AND r2.stage='taken_away' AND r2.deleted=0) " +
            "AND r.register_time LIKE ?";
        for (Map<String, Object> row : jdbcTemplate.queryForList(sql3, yesterday + "%")) {
            Map<String, Object> m = new HashMap<>();
            m.put("handover_no", row.get("handover_no"));
            m.put("stuckType", 3);
            m.put("currentStage", "全检后已登记");
            m.put("nextStage", "待取走");
            result.add(m);
        }

        return result;
    }
}
