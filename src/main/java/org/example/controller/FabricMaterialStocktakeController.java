package org.example.controller;

import org.example.DTO.FabricMaterialStocktakeRequest;
import org.example.service.FabricMaterialStocktakeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/fl/fabricMaterialStocktake")
@PreAuthorize("isAuthenticated()")
public class FabricMaterialStocktakeController {
    private static final Logger log = LoggerFactory.getLogger(FabricMaterialStocktakeController.class);
    private final FabricMaterialStocktakeService service;

    public FabricMaterialStocktakeController(FabricMaterialStocktakeService service) {
        this.service = service;
    }

    @PostMapping("/{action}")
    public ResponseEntity<?> handle(@PathVariable String action, @RequestBody FabricMaterialStocktakeRequest r, Principal principal) {
        Map<String, Object> response = new LinkedHashMap<>();
        String account = principal.getName();
        try {
            Object data;
            switch (action) {
                case "list": data = service.list(r, account); break;
                case "detail": data = service.detail(r, account); break;
                case "exportCompletedDetails": data = service.exportCompletedDetails(account); break;
                case "assign": data = service.assign(r, account); break;
                default: data = service.act(action, r, account);
            }
            response.put("code", 200);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException | DuplicateKeyException e) {
            response.put("code", 400);
            response.put("message", e instanceof DuplicateKeyException ? "面料已有进行中的盘点任务，请刷新" : e.getMessage());
            log.warn("面料派单盘点 account={} action={} taskId={} 拒绝: {}", account, action, r.taskId, e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            log.error("面料派单盘点 account={} action={} taskId={} 失败", account, action, r.taskId, e);
            response.put("code", 500);
            response.put("message", "操作失败，数据库修改已回滚，请刷新重试");
            return ResponseEntity.status(500).body(response);
        }
    }
}
