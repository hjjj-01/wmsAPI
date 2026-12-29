package org.example.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 消息提醒数据访问：消息主表、独立消息员工投递确认记录以及员工端连接会话。
 */
@Repository
public class MessageNotificationRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 创建消息，并为目标消息员工生成投递记录。目标为空时表示所有启用消息员工。
     */
    public Map<String, Object> createNotification(String title,
                                                  String content,
                                                  String level,
                                                  Integer createdBy,
                                                  String createdByName,
                                                  List<Integer> targetEmployeeIds) {
        String insertSql = "INSERT INTO message_notification "
                + "(title, content, level, status, created_by, created_by_name, create_time, publish_time, deleted) "
                + "VALUES (?, ?, ?, 1, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0)";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, title);
            ps.setString(2, content);
            ps.setString(3, level);
            if (createdBy == null) {
                ps.setObject(4, null);
            } else {
                ps.setInt(4, createdBy);
            }
            ps.setString(5, createdByName);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("创建消息失败：未返回消息 ID");
        }
        long notificationId = key.longValue();

        List<Map<String, Object>> recipients = findTargetEmployees(targetEmployeeIds);
        List<Integer> rejectedEmployeeIds = new ArrayList<>();
        if (targetEmployeeIds != null && !targetEmployeeIds.isEmpty()) {
            Set<Integer> accepted = recipients.stream()
                    .map(row -> ((Number) row.get("user_id")).intValue())
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            for (Integer requested : targetEmployeeIds.stream().filter(id -> id != null)
                    .collect(Collectors.toCollection(LinkedHashSet::new))) {
                if (!accepted.contains(requested)) {
                    rejectedEmployeeIds.add(requested);
                }
            }
        }
        // user_id 保留为旧版本兼容，employee_id 是独立消息员工的真实身份。
        String recipientSql = "INSERT INTO message_notification_recipient "
                + "(notification_id, user_id, employee_id, user_name, nick_name, create_time) "
                + "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP) "
                + "ON DUPLICATE KEY UPDATE employee_id=VALUES(employee_id), "
                + "user_name=VALUES(user_name), nick_name=VALUES(nick_name)";
        if (!recipients.isEmpty()) {
            List<Object[]> args = new ArrayList<>();
            for (Map<String, Object> recipient : recipients) {
                int employeeId = ((Number) recipient.get("user_id")).intValue();
                args.add(new Object[]{
                        notificationId,
                        employeeId,
                        employeeId,
                        recipient.get("user_name"),
                        recipient.get("nick_name")
                });
            }
            jdbcTemplate.batchUpdate(recipientSql, args);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", notificationId);
        result.put("recipientCount", recipients.size());
        result.put("rejectedEmployeeIds", rejectedEmployeeIds);
        // 兼容旧客户端/后台字段名称。
        result.put("rejectedUserIds", rejectedEmployeeIds);
        return result;
    }

    private List<Map<String, Object>> findTargetEmployees(List<Integer> targetEmployeeIds) {
        String base = "SELECT e.id AS user_id, e.id AS employee_id, e.name AS user_name, "
                + "d.name AS nick_name FROM message_employee e "
                + "JOIN message_department d ON d.id=e.department_id "
                + "WHERE e.status=1 AND d.status=1";
        if (targetEmployeeIds == null || targetEmployeeIds.isEmpty()) {
            return jdbcTemplate.queryForList(base + " ORDER BY e.id");
        }

        List<Integer> ids = targetEmployeeIds.stream()
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyList();
        }

        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
        return jdbcTemplate.queryForList(
                base + " AND e.id IN (" + placeholders + ") ORDER BY e.id",
                ids.toArray()
        );
    }

    public Map<String, Object> listNotifications(String keyword,
                                                 Integer status,
                                                 int pageNum,
                                                 int pageSize) {
        int safePageNum = pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize < 1 ? 20 : Math.min(pageSize, 200);
        int offset = (safePageNum - 1) * safePageSize;

        StringBuilder where = new StringBuilder(" FROM message_notification n WHERE n.deleted = 0");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            where.append(" AND (n.title LIKE CONCAT('%', ?, '%') OR n.content LIKE CONCAT('%', ?, '%'))");
            params.add(keyword.trim());
            params.add(keyword.trim());
        }
        if (status != null) {
            where.append(" AND n.status = ?");
            params.add(status);
        }

        Integer total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*)" + where.toString(), params.toArray(), Integer.class);
        String sql = "SELECT n.id, n.title, n.content, n.level, n.status, n.created_by, "
                + "n.created_by_name, n.create_time, n.publish_time, "
                + "(SELECT COUNT(*) FROM message_notification_recipient r WHERE r.notification_id=n.id) AS recipient_count, "
                + "(SELECT COUNT(*) FROM message_notification_recipient r "
                + "WHERE r.notification_id=n.id AND r.acknowledged_at IS NOT NULL) AS acknowledged_count"
                + where.toString()
                + " ORDER BY n.id DESC LIMIT ?, ?";
        params.add(offset);
        params.add(safePageSize);

        Map<String, Object> result = new HashMap<>();
        result.put("list", jdbcTemplate.queryForList(sql, params.toArray()));
        result.put("total", total == null ? 0 : total);
        result.put("pageNum", safePageNum);
        result.put("pageSize", safePageSize);
        return result;
    }

    public Map<String, Object> findNotification(Long notificationId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT n.id, n.title, n.content, n.level, n.status, n.created_by, "
                        + "n.created_by_name, n.create_time, n.publish_time, n.deleted, "
                        + "(SELECT COUNT(*) FROM message_notification_recipient r WHERE r.notification_id=n.id) AS recipient_count, "
                        + "(SELECT COUNT(*) FROM message_notification_recipient r "
                        + "WHERE r.notification_id=n.id AND r.acknowledged_at IS NOT NULL) AS acknowledged_count "
                        + "FROM message_notification n WHERE n.id = ?",
                notificationId
        );
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> result = new HashMap<>(rows.get(0));
        result.put("recipients", findRecipients(notificationId));
        return result;
    }

    public List<Map<String, Object>> findRecipients(Long notificationId) {
        return jdbcTemplate.queryForList(
                "SELECT r.id, r.notification_id, r.employee_id, r.user_id, r.user_name, r.user_name AS employee_name, " +
                        "r.nick_name, r.nick_name AS department_name, "
                        + "r.delivered_at, r.acknowledged_at, r.acknowledge_client_id, r.acknowledge_ip, r.create_time "
                        + "FROM message_notification_recipient r WHERE r.notification_id = ? "
                        + "ORDER BY (r.acknowledged_at IS NULL) DESC, COALESCE(r.employee_id, r.user_id) ASC",
                notificationId
        );
    }

    /**
     * 查询员工尚未确认的消息。首次拉取时写入 delivered_at。
     */
    public List<Map<String, Object>> findPendingForUser(Integer employeeId) {
        jdbcTemplate.update(
                "UPDATE message_notification_recipient SET delivered_at = COALESCE(delivered_at, CURRENT_TIMESTAMP) "
                        + "WHERE employee_id = ? AND acknowledged_at IS NULL "
                        + "AND notification_id IN (SELECT id FROM message_notification WHERE status=1 AND deleted=0)",
                employeeId
        );

        return jdbcTemplate.queryForList(
                "SELECT n.id, n.title, n.content, n.level, n.create_time, n.publish_time, "
                        + "r.id AS recipient_id, r.employee_id, r.delivered_at, r.acknowledged_at "
                        + "FROM message_notification_recipient r "
                        + "JOIN message_notification n ON n.id = r.notification_id "
                        + "WHERE r.employee_id = ? AND r.acknowledged_at IS NULL "
                        + "AND n.status = 1 AND n.deleted = 0 "
                        + "ORDER BY n.create_time ASC, n.id ASC",
                employeeId
        );
    }

    /**
     * 查询当前消息员工最近下发的历史消息。历史查询不修改送达/确认状态，
     * 由员工端在启动、手动刷新或发现新消息时主动调用。
     */
    public List<Map<String, Object>> findHistoryForUser(Integer employeeId, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 5));
        return jdbcTemplate.queryForList(
                "SELECT n.id, n.title, n.content, n.level, n.status, n.create_time, n.publish_time, "
                        + "r.delivered_at, r.acknowledged_at, "
                        + "CASE WHEN r.acknowledged_at IS NULL THEN 0 ELSE 1 END AS acknowledged "
                        + "FROM message_notification_recipient r "
                        + "JOIN message_notification n ON n.id = r.notification_id "
                        + "WHERE r.employee_id = ? AND n.deleted = 0 "
                        + "ORDER BY n.create_time DESC, n.id DESC LIMIT " + safeLimit,
                employeeId
        );
    }
    public int acknowledge(Long notificationId, Integer employeeId, String clientId, String ip) {
        return jdbcTemplate.update(
                "UPDATE message_notification_recipient "
                        + "SET delivered_at = COALESCE(delivered_at, CURRENT_TIMESTAMP), "
                        + "acknowledged_at = COALESCE(acknowledged_at, CURRENT_TIMESTAMP), "
                        + "acknowledge_client_id = COALESCE(acknowledge_client_id, ?), "
                        + "acknowledge_ip = COALESCE(acknowledge_ip, ?) "
                        + "WHERE notification_id = ? AND employee_id = ?",
                clientId, ip, notificationId, employeeId
        );
    }

    public int upsertSession(Integer employeeId,
                             String employeeName,
                             String clientId,
                             String deviceName,
                             String clientVersion,
                             String ip) {
        return jdbcTemplate.update(
                "INSERT INTO message_client_session "
                        + "(user_id, employee_id, user_name, client_id, device_name, client_version, "
                        + "first_connected_at, last_seen_at, last_ip, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?, 1) "
                        + "ON DUPLICATE KEY UPDATE employee_id=VALUES(employee_id), user_name=VALUES(user_name), "
                        + "device_name=VALUES(device_name), client_version=VALUES(client_version), "
                        + "last_seen_at=CURRENT_TIMESTAMP, last_ip=VALUES(last_ip), status=1",
                employeeId, employeeId, employeeName, clientId, deviceName, clientVersion, ip
        );
    }

    public int heartbeat(Integer employeeId, String clientId, String ip) {
        return jdbcTemplate.update(
                "UPDATE message_client_session SET last_seen_at=CURRENT_TIMESTAMP, "
                        + "last_ip=?, status=1 WHERE employee_id=? AND client_id=?",
                ip, employeeId, clientId
        );
    }

    public List<Map<String, Object>> listSessions(Integer employeeId, Boolean onlineOnly) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, user_id, employee_id, user_name, client_id, device_name, client_version, "
                        + "first_connected_at, last_seen_at, last_ip, status "
                        + "FROM message_client_session WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (employeeId != null) {
            sql.append(" AND employee_id = ?");
            params.add(employeeId);
        }
        if (Boolean.TRUE.equals(onlineOnly)) {
            sql.append(" AND status = 1 AND last_seen_at >= DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 5 MINUTE)");
        }
        sql.append(" ORDER BY last_seen_at DESC, id DESC");
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }

    /** 当前员工端实例是否已初始化并仍处于可用会话状态。 */
    public boolean hasSession(Integer employeeId, String clientId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM message_client_session WHERE employee_id=? AND client_id=? "
                        + "AND status=1 AND last_seen_at >= DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 24 HOUR)",
                Integer.class, employeeId, clientId);
        return count != null && count > 0;
    }

    /** 已确认消息的幂等判断，避免重复点击时 UPDATE 返回 0。 */
    public boolean isAcknowledged(Long notificationId, Integer employeeId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM message_notification_recipient "
                        + "WHERE notification_id=? AND employee_id=? AND acknowledged_at IS NOT NULL",
                Integer.class, notificationId, employeeId);
        return count != null && count > 0;
    }

    public boolean hasRecipient(Long notificationId, Integer employeeId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM message_notification_recipient r "
                        + "JOIN message_notification n ON n.id=r.notification_id AND n.deleted=0 "
                        + "WHERE r.notification_id=? AND r.employee_id=?",
                Integer.class, notificationId, employeeId);
        return count != null && count > 0;
    }

    public int withdraw(Long notificationId) {
        return jdbcTemplate.update(
                "UPDATE message_notification SET status=0 WHERE id=? AND deleted=0",
                notificationId
        );
    }
}



