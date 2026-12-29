package org.example.controller;

import org.example.model.User;
import org.example.service.PdaRegistrationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/fl/pda")
public class PdaRegistrationController {
    private static final Logger logger = LoggerFactory.getLogger(PdaRegistrationController.class);
    @Autowired
    private PdaRegistrationService registrationService;

    /** 匿名入口：工号、姓名、密码，注册后由用户正常登录。 */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User request) {
        try {
            registrationService.register(request.getUserName(), request.getNickName(), request.getUserPwd());
            return response(200, "注册成功，请使用工号登录");
        } catch (IllegalArgumentException e) {
            return response(400, e.getMessage());
        } catch (DuplicateKeyException e) {
            return response(409, "该工号已注册，请直接登录或联系管理员");
        } catch (ConcurrencyFailureException e) {
            return response(409, "注册请求正在处理中，请稍后重试或尝试登录");
        } catch (Exception e) {
            // 不打印请求、SQL 参数或异常详情，防止密码进入日志或响应。
            logger.error("PDA registration failed: {}", e.getClass().getSimpleName());
            return response(500, "注册失败，请稍后重试或联系管理员");
        }
    }

    private ResponseEntity<Map<String, Object>> response(int code, String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("message", message);
        return ResponseEntity.status(code).body(result);
    }
}
