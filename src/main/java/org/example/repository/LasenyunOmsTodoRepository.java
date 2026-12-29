package org.example.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class LasenyunOmsTodoRepository {
    private final JdbcTemplate jdbc;

    public LasenyunOmsTodoRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> list(String status, int pageNum, int pageSize) {
        int safePage = Math.max(pageNum, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 500);
        int offset = (safePage - 1) * safeSize;
        String where = status == null || status.trim().isEmpty() ? "" : " WHERE todo_status=?";
        Object[] countArgs = where.isEmpty() ? new Object[0] : new Object[]{status.trim()};
        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM fl_lasenyun_oms_todo" + where,
                countArgs, Integer.class);
        String sql = "SELECT id,source_message_id,source_template_code,source_create_time,source_content,"
                + "supplier_no,supplier_name,production_order_no,spu_name,quantity,fabric_audit_status,"
                        + "accessory_audit_status,todo_status,sync_error,is_read,read_by,read_time,built_by,built_time,"
                        + "build_error,target_source_order_id,"
                + "created_at,updated_at FROM fl_lasenyun_oms_todo" + where
                + " ORDER BY source_create_time DESC,id DESC LIMIT ?,?";
        Object[] args = where.isEmpty()
                ? new Object[]{offset, safeSize}
                : new Object[]{status.trim(), offset, safeSize};
        Map<String, Object> result = new HashMap<>();
        result.put("list", jdbc.queryForList(sql, args));
        result.put("total", total == null ? 0 : total);
        result.put("pageNum", safePage);
        result.put("pageSize", safeSize);
        return result;
    }

    public int unreadCount() {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM fl_lasenyun_oms_todo WHERE is_read=0", Integer.class);
        return count == null ? 0 : count;
    }

    public boolean markRead(long id, String operator) {
        return jdbc.update(
                "UPDATE fl_lasenyun_oms_todo SET is_read=1,read_by=?,read_time=CURRENT_TIMESTAMP(3) "
                        + "WHERE id=? AND is_read=0", operator, id) > 0
                || exists(id);
    }

    public boolean markBuilt(long id, String operator) {
        return jdbc.update(
                "UPDATE fl_lasenyun_oms_todo SET todo_status='BUILT',built_by=?,built_time=CURRENT_TIMESTAMP(3),"
                        + "is_read=1,read_by=COALESCE(read_by,?),read_time=COALESCE(read_time,CURRENT_TIMESTAMP(3)) "
                        + "WHERE id=? AND todo_status<>'BUILT'", operator, operator, id) > 0
                || exists(id);
    }

    public Map<String, Object> findById(long id) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT * FROM fl_lasenyun_oms_todo WHERE id=? FOR UPDATE", id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public Long findSourceOrderId(String sourceNo) {
        List<Long> ids = jdbc.query("SELECT fl_source_no_id FROM fl_source_no_table "
                        + "WHERE source_no=? AND complete>0 ORDER BY fl_source_no_id DESC LIMIT 1",
                new Object[]{sourceNo}, (rs, rowNum) -> rs.getLong(1));
        return ids.isEmpty() ? null : ids.get(0);
    }

    public void markBuildSuccess(long id, String operator, long sourceOrderId) {
        jdbc.update("UPDATE fl_lasenyun_oms_todo SET todo_status='BUILT',built_by=?,"
                        + "built_time=CURRENT_TIMESTAMP(3),build_error=NULL,target_source_order_id=?,"
                        + "is_read=1,read_by=COALESCE(read_by,?),"
                        + "read_time=COALESCE(read_time,CURRENT_TIMESTAMP(3)) WHERE id=?",
                operator, sourceOrderId, operator, id);
    }

    /** 合同签订时间已回填到生产单（无需建单）。 */
    public void markFilled(long id, String operator, long sourceOrderId) {
        jdbc.update("UPDATE fl_lasenyun_oms_todo SET todo_status='FILLED',built_by=?,"
                        + "built_time=CURRENT_TIMESTAMP(3),build_error=NULL,target_source_order_id=?,"
                        + "is_read=1,read_by=COALESCE(read_by,?),"
                        + "read_time=COALESCE(read_time,CURRENT_TIMESTAMP(3)) WHERE id=?",
                operator, sourceOrderId, operator, id);
    }

    public void markBuildFailure(long id, String message) {
        jdbc.update("UPDATE fl_lasenyun_oms_todo SET build_error=?,updated_at=CURRENT_TIMESTAMP(3) WHERE id=?",
                message == null || message.length() <= 500 ? message : message.substring(0, 500), id);
    }

    public boolean updateAuditStatus(long id, String fabricAuditStatus, String accessoryAuditStatus,
                                     String todoStatus, String syncError) {
        return jdbc.update("UPDATE fl_lasenyun_oms_todo SET fabric_audit_status=?, " +
                "accessory_audit_status=?, todo_status=?, sync_error=?, updated_at=CURRENT_TIMESTAMP(3) " +
                "WHERE id=?", fabricAuditStatus, accessoryAuditStatus, todoStatus, syncError, id) > 0;
    }

    /**
     * 恢复误删生产单对应的待办。只有辅料系统中不存在有效生产单时才允许恢复，
     * 避免已建单记录被重复放回待建单队列。
     */
    public boolean restoreBuilt(long id) {
        String sql = "UPDATE fl_lasenyun_oms_todo t " +
                "SET todo_status = CASE WHEN t.fabric_audit_status = '2' " +
                "AND t.accessory_audit_status = '2' THEN 'WAIT_BUILD' ELSE 'WAIT_AUDIT' END, " +
                "target_source_order_id = NULL, built_by = NULL, built_time = NULL, " +
                "build_error = NULL, is_read = 0, read_by = NULL, read_time = NULL, " +
                "updated_at = CURRENT_TIMESTAMP(3) " +
                "WHERE t.id = ? AND t.todo_status = 'BUILT' " +
                "AND NOT EXISTS (SELECT 1 FROM fl_source_no_table s " +
                "WHERE s.source_no = t.production_order_no AND s.complete > 0)";
        return jdbc.update(sql, id) > 0;
    }

    private boolean exists(long id) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM fl_lasenyun_oms_todo WHERE id=?", Integer.class, id);
        return count != null && count > 0;
    }
}
