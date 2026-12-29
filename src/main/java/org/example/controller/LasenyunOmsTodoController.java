package org.example.controller;

import org.example.repository.LasenyunOmsTodoRepository;
import org.example.service.PermissionService;
import org.example.service.LasenyunOmsTodoSyncService;
import org.example.service.LasenyunOmsBuildService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/lasenyun/oms/todos")
@PreAuthorize("isAuthenticated()")
public class LasenyunOmsTodoController {
    private final LasenyunOmsTodoRepository repository;
    private final LasenyunOmsTodoSyncService syncService;
    private final LasenyunOmsBuildService buildService;
    private final PermissionService permissionService;

    public LasenyunOmsTodoController(LasenyunOmsTodoRepository repository,
                                      LasenyunOmsTodoSyncService syncService,
                                      LasenyunOmsBuildService buildService,
                                      PermissionService permissionService) {
        this.repository = repository;
        this.syncService = syncService;
        this.buildService = buildService;
        this.permissionService = permissionService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "100") int pageSize) {
        return ResponseEntity.ok(success(repository.list(status, pageNum, pageSize)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Object>> unreadCount() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", repository.unreadCount());
        return ResponseEntity.ok(success(data));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<Map<String, Object>> read(@PathVariable long id,
                                                     Authentication authentication) {
        boolean found = repository.markRead(id, operator(authentication));
        return found ? ResponseEntity.ok(success(id)) : ResponseEntity.notFound().build();
    }

    /** 重新向 OMS 核验待审核生产单的面料/辅料审核状态。 */
    @PostMapping("/{id}/verify-audit")
    public ResponseEntity<Map<String, Object>> verifyAudit(@PathVariable long id) {
        try {
            return ResponseEntity.ok(success(syncService.verifyAudit(id)));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error(e.getMessage()));
        }
    }

    /** 从 OMS 拉取辅料明细并在辅料系统创建生产单，成功后才标记待办为已建单。 */
    @PostMapping("/{id}/build")
    public ResponseEntity<Map<String, Object>> build(@PathVariable long id,
                                                       Authentication authentication) {
        try {
            return ResponseEntity.ok(success(buildService.build(id, operator(authentication))));
        } catch (Exception e) {
            repository.markBuildFailure(id, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error(e.getMessage()));
        }
    }

    /** 兼容旧前端路径；现在执行真正的 OMS 自动建单。 */
    @PostMapping("/{id}/built")
    public ResponseEntity<Map<String, Object>> built(@PathVariable long id,
                                                      Authentication authentication) {
        return build(id, authentication);
    }

    /** 手动回填合同签订时间：把该合同签订待办的消息时间写入已建生产单。 */
    @PostMapping("/{id}/backfill-contract-date")
    public ResponseEntity<Map<String, Object>> backfillContractDate(@PathVariable long id,
                                                                     Authentication authentication) {
        try {
            return ResponseEntity.ok(success(buildService.backfillContractDate(id, operator(authentication))));
        } catch (IllegalStateException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error(e.getMessage()));
        }
    }

    /** 误删辅料生产单后，将对应 OMS 待办恢复为待建单/待审核。 */
    @PostMapping("/{id}/restore")
    public ResponseEntity<Map<String, Object>> restore(@PathVariable long id) {
        if (!repository.restoreBuilt(id)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(error("待办不是已建单状态，或对应生产单仍然存在，无法恢复"));
        }
        return ResponseEntity.ok(success(id));
    }

    /** 记录操作人时统一存「姓名」而不是登录账号，与手工建单的创建人口径一致。 */
    private String operator(Authentication authentication) {
        return authentication == null ? "" : permissionService.findDisplayNameByUsername(authentication.getName());
    }

    private Map<String, Object> success(Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("data", data);
        return result;
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 502);
        result.put("message", message == null ? "OMS 同步失败" : message);
        return result;
    }
}
