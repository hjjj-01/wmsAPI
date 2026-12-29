package org.example.controller;

import org.example.repository.FabricLocationStocktakeRepository;
import org.example.repository.FabricStocktakeExportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@PreAuthorize("isAuthenticated()")
public class FabricStocktakeExportController {
    private static final Logger log = LoggerFactory.getLogger(FabricStocktakeExportController.class);
    private final FabricStocktakeExportRepository exports;
    private final FabricLocationStocktakeRepository users;

    public FabricStocktakeExportController(FabricStocktakeExportRepository exports, FabricLocationStocktakeRepository users) {
        this.exports = exports;
        this.users = users;
    }

    // 独立精确路由，不修改现有盘点操作控制器，避免并行开发冲突。
    @PostMapping("/api/fl/fabricLocationStocktake/exportAllDetails")
    public ResponseEntity<?> allDetails(Principal principal) {
        Map<String, Object> response = new LinkedHashMap<>();
        try {
            users.user(principal.getName());
            response.put("data", exports.allDetails());
            response.put("code", 200);
            log.info("面料库位盘点全部明细导出 account={}", principal.getName());
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            log.error("面料库位盘点全部明细导出失败", e);
            response.put("code", 500);
            response.put("message", "盘点明细导出失败，请重试或联系管理员检查日志");
            return ResponseEntity.status(500).body(response);
        }
    }
}
