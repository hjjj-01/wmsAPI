package org.example.controller;

import org.example.DTO.FabricInfoChangeRequest;
import org.example.service.FabricInfoChangeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/fl/fabricInfoChange")
@PreAuthorize("isAuthenticated()")
public class FabricInfoChangeController {
    private static final String USER_QUERY = "hasAnyAuthority('fl:user:list','system:user:list')";
    private final FabricInfoChangeService service;

    public FabricInfoChangeController(FabricInfoChangeService service) {
        this.service = service;
    }

    @PostMapping("/material")
    public Map<String, Object> material(@RequestBody FabricInfoChangeRequest request) {
        return success(service.material(request.fabricCode));
    }

    @PostMapping("/submit")
    public Map<String, Object> submit(@RequestBody FabricInfoChangeRequest request, Principal principal) {
        service.submit(request, principal.getName());
        return success(null);
    }

    @PostMapping("/edit")
    @PreAuthorize(USER_QUERY)
    public Map<String, Object> edit(@RequestBody FabricInfoChangeRequest request) {
        return success(service.edit(request));
    }

    @PostMapping("/batch-edit")
    @PreAuthorize(USER_QUERY)
    public Map<String, Object> batchEdit(@RequestBody FabricInfoChangeRequest.BatchEdit request) {
        return success(service.batchEdit(request));
    }

    @PostMapping("/list")
    @PreAuthorize(USER_QUERY)
    public Map<String, Object> list(@RequestBody FabricInfoChangeRequest request) {
        return success(service.list(request));
    }

    @GetMapping("/pending-count")
    @PreAuthorize(USER_QUERY)
    public Map<String, Object> pendingCount() {
        return success(Collections.singletonMap("count", service.pendingCount()));
    }

    @PostMapping("/review")
    @PreAuthorize(USER_QUERY)
    public Map<String, Object> review(@RequestBody FabricInfoChangeRequest request, Principal principal) {
        service.review(request, principal.getName());
        return success(null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> invalid(IllegalArgumentException error) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 400);
        result.put("message", error.getMessage());
        return ResponseEntity.badRequest().body(result);
    }

    private Map<String, Object> success(Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("data", data);
        return result;
    }
}
