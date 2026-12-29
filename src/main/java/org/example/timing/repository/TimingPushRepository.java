package org.example.timing.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Durable claims prevent duplicate scheduled deliveries across processes and restarts. */
@Repository
public class TimingPushRepository {
    private final JdbcTemplate jdbc;

    public TimingPushRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean claim(String key, String type, LocalDate referenceDate, LocalDate workDate,
                         String actor, String hash, int count, String now) {
        try {
            return jdbc.update("insert into timing_attendance_push_log "
                            + "(request_key,push_type,reference_date,work_date,triggered_by,payload_hash,employee_count,status,created_at,updated_at) "
                            + "values(?,?,?,?,?,?,?,'SENDING',?,?)",
                    key, type, referenceDate.toString(), workDate.toString(), actor, hash, count, now, now) == 1;
        } catch (DuplicateKeyException duplicate) { return false; }
    }

    public Map<String, Object> find(String key) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "select push_type,reference_date,work_date,payload_hash,employee_count,status,message_count,updated_at "
                        + "from timing_attendance_push_log where request_key=?", key);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public void finish(String key, String status, int messageCount, String messageIds, String error, String now) {
        int updated = jdbc.update("update timing_attendance_push_log set status=?,message_count=?,message_ids=?,"
                        + "error_message=?,updated_at=? where request_key=? and status='SENDING'",
                status, messageCount, messageIds, error, now, key);
        if (updated != 1) throw new IllegalStateException("发送记录更新失败，请核对目标是否收到消息后再操作");
    }
}
