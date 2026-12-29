package org.example.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息员工名单及部门数据访问。
 *
 * <p>消息员工和后台 user_table 完全独立。员工端注册时由服务端生成
 * opaque bearer token，仅保存 SHA-256 摘要，避免把可登录令牌明文落库。</p>
 */
@Repository
public class MessageEmployeeRepository {
    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<Map<String, Object>> listDepartments(boolean enabledOnly) {
        String sql = "SELECT id, name, status, sort_order AS sortOrder, created_at AS createdAt, "
                + "updated_at AS updatedAt FROM message_department";
        if (enabledOnly) {
            sql += " WHERE status = 1";
        }
        sql += " ORDER BY sort_order ASC, id ASC";
        return jdbcTemplate.queryForList(sql);
    }

    public Map<String, Object> findDepartment(Long id) {
        if (id == null) {
            return null;
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, name, status, sort_order AS sortOrder, created_at AS createdAt, "
                        + "updated_at AS updatedAt FROM message_department WHERE id = ?", id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public Map<String, Object> addDepartment(String name, Integer sortOrder, Integer status) {
        int safeSortOrder = sortOrder == null ? 0 : sortOrder;
        int safeStatus = status == null || status == 1 ? 1 : 0;
        jdbcTemplate.update(
                "INSERT INTO message_department (name, status, sort_order, created_at, updated_at) "
                        + "VALUES (?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                name, safeStatus, safeSortOrder);
        return findDepartmentByName(name);
    }

    public Map<String, Object> findDepartmentByName(String name) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, name, status, sort_order AS sortOrder, created_at AS createdAt, "
                        + "updated_at AS updatedAt FROM message_department WHERE name = ?", name);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public int updateDepartment(Long id, String name, Integer sortOrder, Integer status) {
        StringBuilder sql = new StringBuilder("UPDATE message_department SET updated_at=CURRENT_TIMESTAMP");
        List<Object> args = new ArrayList<>();
        if (name != null) {
            sql.append(", name=?");
            args.add(name);
        }
        if (sortOrder != null) {
            sql.append(", sort_order=?");
            args.add(sortOrder);
        }
        if (status != null) {
            sql.append(", status=?");
            args.add(status == 0 ? 0 : 1);
        }
        sql.append(" WHERE id=?");
        args.add(id);
        return jdbcTemplate.update(sql.toString(), args.toArray());
    }

    public int deleteDepartment(Long id) {
        // 员工记录保留审计链路，删除部门前将其置为停用；真正删除会破坏历史部门快照。
        return jdbcTemplate.update("UPDATE message_department SET status=0, updated_at=CURRENT_TIMESTAMP WHERE id=?", id);
    }

    /**
     * 按客户端安装实例注册/更新员工。返回 token 明文只在本次响应中出现。
     */
    public Map<String, Object> register(String name,
                                        Long departmentId,
                                        String serverAddress,
                                        String clientId,
                                        String deviceName,
                                        String clientVersion,
                                        String ip) {
        Map<String, Object> department = findDepartment(departmentId);
        if (department == null || ((Number) department.get("status")).intValue() != 1) {
            throw new IllegalArgumentException("部门不存在或已停用");
        }

        String token = generateToken();
        String tokenHash = sha256(token);
        List<Map<String, Object>> existing = jdbcTemplate.queryForList(
                "SELECT id FROM message_employee WHERE client_id=? LIMIT 1", clientId);
        long employeeId;
        if (existing.isEmpty()) {
            jdbcTemplate.update(
                    "INSERT INTO message_employee "
                            + "(name, department_id, server_address, client_id, token_hash, device_name, client_version, "
                            + "status, first_registered_at, last_connected_at, last_ip) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?)",
                    name, departmentId, serverAddress, clientId, tokenHash, deviceName, clientVersion, ip);
            Number key = jdbcTemplate.queryForObject("SELECT id FROM message_employee WHERE client_id=?", Number.class, clientId);
            if (key == null) {
                throw new IllegalStateException("注册员工失败：未返回员工 ID");
            }
            employeeId = key.longValue();
        } else {
            employeeId = ((Number) existing.get(0).get("id")).longValue();
            int updated = jdbcTemplate.update(
                    "UPDATE message_employee SET name=?, department_id=?, server_address=?, token_hash=?, "
                            + "device_name=?, client_version=?, status=1, last_connected_at=CURRENT_TIMESTAMP, last_ip=? "
                            + "WHERE id=?",
                    name, departmentId, serverAddress, tokenHash, deviceName, clientVersion, ip, employeeId);
            if (updated == 0) {
                throw new IllegalStateException("注册员工失败：员工记录不存在");
            }
        }

        Map<String, Object> employee = findEmployee(employeeId);
        Map<String, Object> result = employee == null
                ? new LinkedHashMap<>() : new LinkedHashMap<>(employee);
        result.put("token", token);
        result.put("employeeId", employeeId);
        result.put("id", employeeId);
        result.put("employeeName", name);
        result.put("name", name);
        result.put("department", department);
        return result;
    }

    public Map<String, Object> findEmployee(Long id) {
        if (id == null) {
            return null;
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT e.id, e.id AS employeeId, e.name, e.name AS employeeName, e.department_id AS departmentId, "
                        + "d.name AS departmentName, e.server_address AS serverAddress, e.client_id AS clientId, "
                        + "e.device_name AS deviceName, e.client_version AS clientVersion, e.status, "
                        + "e.first_registered_at AS firstRegisteredAt, e.last_connected_at AS lastConnectedAt, "
                        + "e.last_ip AS lastIp FROM message_employee e "
                        + "LEFT JOIN message_department d ON d.id=e.department_id WHERE e.id=?", id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<Map<String, Object>> listEmployees(Integer status, Long departmentId) {
        StringBuilder sql = new StringBuilder(
                "SELECT e.id, e.id AS employeeId, e.name, e.name AS employeeName, e.department_id AS departmentId, "
                        + "d.name AS departmentName, e.server_address AS serverAddress, e.client_id AS clientId, "
                        + "e.device_name AS deviceName, e.client_version AS clientVersion, e.status, "
                        + "e.first_registered_at AS firstRegisteredAt, e.last_connected_at AS lastConnectedAt, "
                        + "e.last_ip AS lastIp FROM message_employee e "
                        + "LEFT JOIN message_department d ON d.id=e.department_id WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (status != null) {
            sql.append(" AND e.status=?");
            args.add(status);
        }
        if (departmentId != null) {
            sql.append(" AND e.department_id=?");
            args.add(departmentId);
        }
        sql.append(" ORDER BY d.sort_order ASC, e.name ASC, e.id ASC");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public Map<String, Object> findByToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT e.id, e.id AS employeeId, e.name, e.name AS employeeName, e.department_id AS departmentId, "
                        + "d.name AS departmentName, e.server_address AS serverAddress, e.client_id AS clientId, e.status "
                        + "FROM message_employee e LEFT JOIN message_department d ON d.id=e.department_id "
                        + "WHERE e.token_hash=? AND e.status=1", sha256(token.trim()));
        return rows.isEmpty() ? null : rows.get(0);
    }

    public boolean isActiveEmployee(Long id) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM message_employee WHERE id=? AND status=1", Integer.class, id);
        return count != null && count > 0;
    }

    public int touchEmployee(Long id, String clientId, String deviceName, String clientVersion, String ip) {
        return jdbcTemplate.update(
                "UPDATE message_employee SET client_id=COALESCE(?, client_id), device_name=COALESCE(?, device_name), "
                        + "client_version=COALESCE(?, client_version), last_connected_at=CURRENT_TIMESTAMP, last_ip=?, status=1 "
                        + "WHERE id=? AND status=1", clientId, deviceName, clientVersion, ip, id);
    }

    public void disableEmployee(Long id) {
        jdbcTemplate.update("UPDATE message_employee SET status=0 WHERE id=?", id);
    }

    public static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte item : digest) {
                hex.append(String.format("%02x", item & 0xff));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("当前 JRE 不支持 SHA-256", e);
        }
    }
}


