package org.example.controller;

import org.example.model.FullInspectionHandover;
import org.example.model.FullInspectionHandoverItem;
import org.example.model.FullInspectionHandoverRegister;
import org.example.service.FullInspectionHandoverService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/fullInspectionHandover")
public class FullInspectionHandoverController {
    @Autowired
    private FullInspectionHandoverService fullInspectionHandoverService;

    // ==================== 后台管理 ====================

    @PostMapping("/admin/getNextHandoverNo")
    /**
     * POST /api/fullInspectionHandover/admin/getNextHandoverNo：生成下一张全检交接单号。
     */
    public ResponseEntity<?> getNextHandoverNo() {
        Map<String, Object> response = new HashMap<>();
        try {
            String handoverNo = fullInspectionHandoverService.getNextHandoverNo();
            response.put("code", 200);
            response.put("data", handoverNo);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", "服务器错误：" + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/admin/createHandover")
    /**
     * POST /api/fullInspectionHandover/admin/createHandover：创建全检交接单及明细。
     */
    public ResponseEntity<?> createHandover(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Map<String, Object> result = fullInspectionHandoverService.createHandover(params);
            response.put("code", 200);
            response.put("data", result);
            response.put("message", "创建成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", "服务器错误：" + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/admin/listHandover")
    /**
     * POST /api/fullInspectionHandover/admin/listHandover：分页查询全检交接单列表。
     */
    public ResponseEntity<?> listHandover(@RequestBody FullInspectionHandover handover) {
        Map<String, Object> response = new HashMap<>();
        try {
            Map<String, Object> result = fullInspectionHandoverService.listHandover(handover);
            response.put("code", 200);
            response.put("data", result.get("list"));
            response.put("count", result.get("total"));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", "服务器错误：" + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/admin/getHandoverDetail")
    /**
     * POST /api/fullInspectionHandover/admin/getHandoverDetail：查询交接单及其明细详情。
     */
    public ResponseEntity<?> getHandoverDetail(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer handoverId = Integer.parseInt(params.get("handoverId").toString());
            Map<String, Object> detail = fullInspectionHandoverService.getHandoverDetail(handoverId);
            response.put("code", 200);
            response.put("data", detail);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", "服务器错误：" + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/admin/deleteHandover")
    /**
     * POST /api/fullInspectionHandover/admin/deleteHandover：删除指定全检交接单。
     */
    public ResponseEntity<?> deleteHandover(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer handoverId = Integer.parseInt(params.get("handoverId").toString());
            boolean success = fullInspectionHandoverService.deleteHandover(handoverId);
            response.put("code", success ? 200 : 400);
            response.put("message", success ? "删除成功" : "删除失败");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", "服务器错误：" + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/admin/updateItem")
    /**
     * POST /api/fullInspectionHandover/admin/updateItem：更新全检交接单明细项。
     */
    public ResponseEntity<?> updateItem(@RequestBody FullInspectionHandoverItem item) {
        Map<String, Object> response = new HashMap<>();
        try {
            boolean success = fullInspectionHandoverService.updateHandoverItem(item);
            response.put("code", success ? 200 : 400);
            response.put("message", success ? "更新成功" : "更新失败");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", "服务器错误：" + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    // ==================== 全检员工操作 ====================

    @PostMapping("/staff/scanHandover")
    /**
     * POST /api/fullInspectionHandover/staff/scanHandover：员工扫描交接单号并获取交接信息。
     */
    public ResponseEntity<?> scanHandover(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String handoverNo = (String) params.get("handoverNo");
            Map<String, Object> handover = fullInspectionHandoverService.scanHandover(handoverNo);
            if (handover == null) {
                response.put("code", 404);
                response.put("message", "未找到该交接单");
                return ResponseEntity.ok(response);
            }
            response.put("code", 200);
            response.put("data", handover);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", "服务器错误：" + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/staff/completeItem")
    /**
     * POST /api/fullInspectionHandover/staff/completeItem：员工完成交接单中的单个明细项。
     */
    public ResponseEntity<?> completeItem(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            Integer itemId = Integer.parseInt(params.get("itemId").toString());
            String operator = (String) params.get("operator");
            String time = (String) params.get("time");
            Map<String, Object> result = fullInspectionHandoverService.completeItem(itemId, operator, time);
            response.put("code", 200);
            response.put("data", result);
            response.put("message", result.get("success").equals(true) ? "操作成功" : "操作失败");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", "服务器错误：" + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/staff/completeHandover")
    /**
     * POST /api/fullInspectionHandover/staff/completeHandover：员工提交整张交接单完成状态。
     */
    public ResponseEntity<?> completeHandover(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String handoverNo = (String) params.get("handoverNo");
            String time = (String) params.get("time");
            boolean success = fullInspectionHandoverService.completeHandover(handoverNo, time);
            response.put("code", success ? 200 : 400);
            response.put("message", success ? "交接单已完成" : "操作失败");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", "服务器错误：" + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    // ==================== 环节登记 ====================

    @PostMapping("/register/add")
    /**
     * POST /api/fullInspectionHandover/register/add：登记全检交接环节记录。
     */
    public ResponseEntity<?> addRegister(@RequestBody FullInspectionHandoverRegister register) {
        Map<String, Object> response = new HashMap<>();
        try {
            boolean success = fullInspectionHandoverService.addRegister(register);
            response.put("code", 200);
            response.put("message", "登记成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @PostMapping("/register/list")
    /**
     * POST /api/fullInspectionHandover/register/list：查询指定交接单的环节登记记录。
     */
    public ResponseEntity<?> getRegisterList(@RequestBody Map<String, Object> params) {
        Map<String, Object> response = new HashMap<>();
        try {
            String handoverNo = (String) params.get("handoverNo");
            List<Map<String, Object>> registers = fullInspectionHandoverService.getRegisters(handoverNo);
            response.put("code", 200);
            response.put("data", registers);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", "服务器错误：" + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }
}
