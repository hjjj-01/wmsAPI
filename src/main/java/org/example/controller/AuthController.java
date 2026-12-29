package org.example.controller;

import org.example.service.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/** 权限控制：提供前端初始化当前用户和权限所需的接口。 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private PermissionService permissionService;

    @GetMapping("/me")
    /**
     * GET /api/auth/me：获取当前登录用户及其权限信息。
     */
    public ResponseEntity<?> currentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Integer userId = permissionService.findActiveUserIdByUsername(authentication.getName());
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", permissionService.getCurrentUser(userId));
        return ResponseEntity.ok(response);
    }
}
