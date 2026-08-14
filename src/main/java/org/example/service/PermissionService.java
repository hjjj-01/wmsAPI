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
