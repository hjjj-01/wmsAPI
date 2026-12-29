package org.example.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 权限控制：角色、权限及用户角色分配接口。 */
@RestController
@RequestMapping("/api/auth/admin")
@PreAuthorize("hasAuthority('system:auth:manage')")
public class PermissionAdminController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/roles")
    /**
     * GET /api/auth/admin/roles：按系统查询角色列表。
     */
    public List<Map<String, Object>> roles(
            @RequestParam(required = false) String systemCode) {
        if (systemCode == null || systemCode.trim().isEmpty()) {
            return jdbcTemplate.queryForList(
                    "SELECT id, role_code, role_name, system_code, status "
                            + "FROM sys_role ORDER BY system_code, role_name"
            );
        }

        return jdbcTemplate.queryForList(
                "SELECT id, role_code, role_name, system_code, status "
                        + "FROM sys_role WHERE system_code = ? ORDER BY role_name",
                systemCode
        );
    }

    @GetMapping("/permissions")
    /**
     * GET /api/auth/admin/permissions：按系统查询权限列表。
     */
    public List<Map<String, Object>> permissions(
            @RequestParam(required = false) String systemCode) {
        String columns = "SELECT id, permission_code, permission_name, "
                + "system_code, type, path, status FROM sys_permission";

        if (systemCode == null || systemCode.trim().isEmpty()) {
            return jdbcTemplate.queryForList(columns + " ORDER BY system_code, permission_code");
        }

        return jdbcTemplate.queryForList(
                columns + " WHERE system_code = ? ORDER BY permission_code",
                systemCode
        );
    }

    @GetMapping("/user-roles")
    /**
     * GET /api/auth/admin/user-roles：查询用户已分配的角色 ID。
     */
    public List<Integer> userRoles(@RequestParam Integer userId) {
        return jdbcTemplate.query(
                "SELECT role_id FROM sys_user_role WHERE user_id = ?",
                new Object[]{userId},
                (rs, rowNum) -> rs.getInt("role_id")
        );
    }

    @GetMapping("/role-permissions")
    /**
     * GET /api/auth/admin/role-permissions：查询角色已分配的权限 ID。
     */
    public List<Integer> rolePermissions(@RequestParam Integer roleId) {
        return jdbcTemplate.query(
                "SELECT permission_id FROM sys_role_permission WHERE role_id = ?",
                new Object[]{roleId},
                (rs, rowNum) -> rs.getInt("permission_id")
        );
    }

    @PostMapping("/roles")
    /**
     * POST /api/auth/admin/roles：新增系统角色。
     */
    public Map<String, Object> createRole(@RequestBody Map<String, Object> body) {
        jdbcTemplate.update(
                "INSERT INTO sys_role(role_code, role_name, system_code, status) VALUES (?, ?, ?, 1)",
                body.get("roleCode"),
                body.get("roleName"),
                body.get("systemCode")
        );
        return successResponse();
    }

    @PostMapping("/role-permissions")
    /**
     * POST /api/auth/admin/role-permissions：保存角色的权限分配关系。
     */
    public Map<String, Object> saveRolePermissions(@RequestBody Map<String, Object> body) {
        Number roleId = (Number) body.get("roleId");
        List<?> permissionIds = (List<?>) body.get("permissionIds");

        jdbcTemplate.update(
                "DELETE FROM sys_role_permission WHERE role_id = ?",
                roleId.intValue()
        );

        if (permissionIds != null) {
            for (Object permissionId : permissionIds) {
                jdbcTemplate.update(
                        "INSERT INTO sys_role_permission(role_id, permission_id) VALUES (?, ?)",
                        roleId.intValue(),
                        ((Number) permissionId).intValue()
                );
            }
        }

        return successResponse();
    }

    @PostMapping("/user-roles")
    /**
     * POST /api/auth/admin/user-roles：保存用户的角色分配关系。
     */
    public Map<String, Object> saveUserRoles(@RequestBody Map<String, Object> body) {
        Number userId = (Number) body.get("userId");
        List<?> roleIds = (List<?>) body.get("roleIds");

        jdbcTemplate.update(
                "DELETE FROM sys_user_role WHERE user_id = ?",
                userId.intValue()
        );

        if (roleIds != null) {
            for (Object roleId : roleIds) {
                jdbcTemplate.update(
                        "INSERT INTO sys_user_role(user_id, role_id) VALUES (?, ?)",
                        userId.intValue(),
                        ((Number) roleId).intValue()
                );
            }
        }

        return successResponse();
    }

    private Map<String, Object> successResponse() {
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "操作成功");
        return response;
    }
}
