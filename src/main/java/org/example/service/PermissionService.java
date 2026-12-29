package org.example.service;

import org.example.repository.PermissionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 权限控制：将数据库权限转换为 Spring Security authorities。 */
@Service
public class PermissionService {

    @Autowired
    private PermissionRepository permissionRepository;

    public Integer findActiveUserIdByUsername(String username) {
        return permissionRepository.findActiveUserIdByUsername(username);
    }

    /**
     * 登录账号 → 显示姓名（user_table.nick_name）。
     * 与手工建单的「创建人」口径保持一致（手工单存的是姓名，不是账号）；
     * 账号查不到时回退为账号本身。
     */
    public String findDisplayNameByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return "";
        }
        String nickName = permissionRepository.findDisplayNameByUsername(username.trim());
        return nickName == null || nickName.trim().isEmpty() ? username.trim() : nickName.trim();
    }

    public List<GrantedAuthority> getAuthoritiesByUserId(Integer userId) {
        return permissionRepository.findPermissionCodesByUserId(userId)
                .stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
    }

    public Map<String, Object> getCurrentUser(Integer userId) {
        Map<String, Object> user = permissionRepository.findUserById(userId);
        user.put("permissions", permissionRepository.findPermissionCodesByUserId(userId));
        return user;
    }
}
