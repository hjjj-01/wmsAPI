package org.example.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 权限控制：统一读取 fl/system 的 RBAC 数据。 */
@Repository
public class PermissionRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 按登录账号取显示名（nick_name）；账号不存在或未启用时返回 null。 */
    public String findDisplayNameByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        List<String> names = jdbcTemplate.query(
                "SELECT nick_name FROM user_table WHERE user_name = ? AND user_status = 1",
                new Object[]{username.trim()},
                (rs, rowNum) -> rs.getString("nick_name"));
        return names.isEmpty() ? null : names.get(0);
    }

    public Integer findActiveUserIdByUsername(String username) {
        String sql = "SELECT user_id "
                + "FROM user_table "
                + "WHERE user_name = ? AND user_status = 1";

        List<Integer> ids = jdbcTemplate.query(
                sql,
                new Object[]{username},
                (rs, rowNum) -> rs.getInt("user_id")
        );

        return ids.isEmpty() ? null : ids.get(0);
    }

    public List<String> findPermissionCodesByUserId(Integer userId) {
        if (userId == null) {
            return Collections.emptyList();
        }

        String sql = "SELECT DISTINCT p.permission_code "
                + "FROM sys_user_role ur "
                + "JOIN sys_role r ON r.id = ur.role_id AND r.status = 1 "
                + "JOIN sys_role_permission rp ON rp.role_id = r.id "
                + "JOIN sys_permission p ON p.id = rp.permission_id AND p.status = 1 "
                + "WHERE ur.user_id = ? "
                + "ORDER BY p.permission_code";

        return jdbcTemplate.query(
                sql,
                new Object[]{userId},
                (rs, rowNum) -> rs.getString("permission_code")
        );
    }

    public Map<String, Object> findUserById(Integer userId) {
        if (userId == null) {
            return new LinkedHashMap<>();
        }

        String sql = "SELECT user_id, user_name, nick_name, user_status, create_time "
                + "FROM user_table WHERE user_id = ?";

        List<Map<String, Object>> rows = jdbcTemplate.query(
                sql,
                new Object[]{userId},
                (rs, rowNum) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("userId", rs.getInt("user_id"));
                    row.put("userName", rs.getString("user_name"));
                    row.put("nickName", rs.getString("nick_name"));
                    row.put("userStatus", rs.getInt("user_status"));
                    row.put("createTime", rs.getString("create_time"));
                    return row;
                }
        );

        return rows.isEmpty() ? new LinkedHashMap<>() : rows.get(0);
    }
}
