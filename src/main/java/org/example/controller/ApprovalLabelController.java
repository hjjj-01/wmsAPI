package org.example.controller;

import org.example.service.ApprovalLabelService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/fl/{module:accessoryNameChange|fabricInfoChange}")
@PreAuthorize("hasAnyAuthority('fl:user:list','system:user:list')")
public class ApprovalLabelController {
    private final ApprovalLabelService labels;

    public ApprovalLabelController(ApprovalLabelService labels) {
        this.labels = labels;
    }

    @PostMapping("/print-labels")
    public Map<String, Object> labels(@PathVariable String module, @RequestBody List<Long> ids) {
        return success(labels.labels(module, ids));
    }

    @PostMapping("/mark-printed")
    public Map<String, Object> markPrinted(@PathVariable String module, @RequestBody List<Long> ids, Principal principal) {
        labels.markPrinted(module, ids, principal.getName());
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
