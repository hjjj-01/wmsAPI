package org.example.controller;

import org.example.service.LasenyunOmsAuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/lasenyun/oms")
public class LasenyunOmsAuthController {
    private final LasenyunOmsAuthService authService;

    public LasenyunOmsAuthController(LasenyunOmsAuthService authService) {
        this.authService = authService;
    }

    /** 获取 Lasenyun OMS accessToken；账号密码只从后端配置读取。 */
    @PostMapping("/login")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> login() {
        Map<String, Object> response = new LinkedHashMap<>();
        try {
            response.put("code", 200);
            response.put("data", authService.login());
            response.put("message", "Lasenyun OMS 登录成功");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (IllegalStateException e) {
            response.put("code", 502);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(response);
        }
    }
}
