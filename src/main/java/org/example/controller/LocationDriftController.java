package org.example.controller;

import org.example.DTO.LocationDriftRequest;
import org.example.service.LocationDriftService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/fl/locationDrift")
@PreAuthorize("isAuthenticated()")
public class LocationDriftController {
    private static final Logger logger = LoggerFactory.getLogger(LocationDriftController.class);
    private final LocationDriftService service;

    public LocationDriftController(LocationDriftService service) {
        this.service = service;
    }

    @PostMapping("/{action}")
    public ResponseEntity<?> handle(@PathVariable String action, @RequestBody LocationDriftRequest request,
                                    Principal principal) {
        Map<String, Object> response = new LinkedHashMap<>();
        try {
            Object data;
            switch (action) {
                case "load": data = service.load(request); break;
                case "lookup": data = service.lookup(request); break;
                case "submit": data = service.submit(request, principal.getName()); break;
                case "list": data = service.list(request); break;
                case "export": data = service.exportRecords(request); break;
                default: throw new IllegalArgumentException("不支持的操作");
            }
            response.put("code", 200);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            logger.error("库位漂移核验失败 action={} storageCode={} batchId={}", action, request.storageCode, request.batchId, e);
            response.put("code", 500);
            response.put("message", "操作失败，请重试；如持续失败请联系管理员");
            return ResponseEntity.status(500).body(response);
        }
    }
}
