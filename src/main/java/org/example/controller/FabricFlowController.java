package org.example.controller;

import org.example.DTO.FabricFlowQuery;
import org.example.repository.FabricFlowRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/fl")
public class FabricFlowController {
    @Autowired
    private FabricFlowRepository repository;

    @PostMapping("/getFabricInventoryFlow")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> query(@RequestBody FabricFlowQuery request) {
        Map<String, Object> result = new HashMap<>();
        try {
            result.put("data", repository.query(request));
            result.put("code", 200);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            result.put("code", 400); result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
}
