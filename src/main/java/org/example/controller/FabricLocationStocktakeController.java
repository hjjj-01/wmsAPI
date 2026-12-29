package org.example.controller;

import org.example.DTO.FabricLocationStocktakeRequest;
import org.example.service.FabricLocationStocktakeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api/fl/fabricLocationStocktake")
@PreAuthorize("isAuthenticated()")
public class FabricLocationStocktakeController {
    private final FabricLocationStocktakeService service;
    private static final Logger log = LoggerFactory.getLogger(FabricLocationStocktakeController.class);
    public FabricLocationStocktakeController(FabricLocationStocktakeService service) { this.service=service; }
    @PostMapping("/{action}")
    public ResponseEntity<?> handle(@PathVariable String action, @RequestBody FabricLocationStocktakeRequest r, Principal principal) {
        Map<String,Object> response = new LinkedHashMap<>();
        try {
            String account = principal.getName();
            Object data;
            switch (action) {
                case "list": data=service.list(r,account); break;
                case "detail": data=service.detail(r,account); break;
                case "import": data=service.importLocations(r,account); break;
                case "assign": data=service.create(r,account); break;
                default: data=service.act(action,r,account);
            }
            response.put("code",200); response.put("data",data);
            if (!Arrays.asList("list","detail").contains(action))
                log.info("面料库位盘点 account={} action={} taskId={} fabricCode={} 请求成功",account,action,r.taskId,r.fabricCode);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException | DuplicateKeyException e) {
            if (e.getCause() != null) {
                log.error("面料库位盘点 account={} action={} taskId={} 失败",principal.getName(),action,r.taskId,e);
            } else {
                log.warn("面料库位盘点 account={} action={} taskId={} 拒绝: {}",principal.getName(),action,r.taskId,e.getMessage());
            }
            response.put("code",400); response.put("message", e instanceof DuplicateKeyException ? "跺脚架已有进行中的任务，请刷新" : e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            log.error("面料库位盘点 account={} action={} taskId={} 失败",principal.getName(),action,r.taskId,e);
            response.put("code",500); response.put("message","操作失败，本次数据库修改已回滚，请刷新重试；如持续失败请联系管理员检查日志");
            return ResponseEntity.status(500).body(response);
        }
    }
}
