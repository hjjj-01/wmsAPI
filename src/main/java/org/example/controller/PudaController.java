package org.example.controller;

import org.example.model.PudaBagBarcodeRequest;
import org.example.model.PudaBagDeleteRequest;
import org.example.model.PudaBagName;
import org.example.model.PudaBagRecord;
import org.example.model.PudaBagScan;
import org.example.model.PudaBackGoods;
import org.example.model.PudaCompany;
import org.example.model.PudaPdaRecord;
import org.example.service.PudaFeishuIdentityService;
import org.example.service.PudaMdmRegistrationService;
import org.example.service.PudaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/puda")
public class PudaController {
    private static final Logger logger = LoggerFactory.getLogger(PudaController.class);
    private final PudaService service;
    private final PudaFeishuIdentityService feishuIdentity;
    private final PudaMdmRegistrationService mdmRegistrationService;

    public PudaController(PudaService service, PudaFeishuIdentityService feishuIdentity,
                          PudaMdmRegistrationService mdmRegistrationService) {
        this.service = service;
        this.feishuIdentity = feishuIdentity;
        this.mdmRegistrationService = mdmRegistrationService;
    }

    @GetMapping("/checkCompany")
    public ResponseEntity<Map<String, Object>> checkCompany() {
        try {
            List<PudaCompany> companies = service.checkCompany();
            Map<String, Object> result = message("查询成功");
            result.put("status", 200);
            result.put("data", companies);
            return ResponseEntity.ok(result);
        } catch (DataAccessException e) {
            logger.error("Puda company query failed: {}", e.getClass().getSimpleName());
            Map<String, Object> result = message("查询失败");
            result.put("status", 500);
            return ResponseEntity.status(500).body(result);
        }
    }

    @PostMapping("/commitOrders")
    public ResponseEntity<Map<String, Object>> commitOrders(@RequestBody List<PudaBackGoods> records) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (service.commitBackOrders(records)) {
                result.put("code", 200);
                result.put("message", "提交成功");
                return ResponseEntity.ok(result);
            }
        } catch (DataAccessException e) {
            logger.error("Puda back-order write failed: {}", e.getClass().getSimpleName());
        } catch (Exception e) {
            logger.error("Puda back-order commit failed: {}", e.getClass().getSimpleName());
            result.put("code", 500);
            result.put("message", "服务器错误");
            return ResponseEntity.status(500).body(result);
        }
        result.put("code", 500);
        result.put("message", "提交失败1");
        return ResponseEntity.status(500).body(result);
    }

    @GetMapping("/getOrdersList")
    public ResponseEntity<Map<String, Object>> getOrdersList() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<PudaBackGoods> orders = service.getBackOrdersList();
            result.put("status", 200);
            result.put("message", "查询成功");
            result.put("data", orders);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Puda back-order list query failed: {}", e.getClass().getSimpleName());
            result.put("status", 500);
            result.put("message", "查询失败");
            return ResponseEntity.status(500).body(result);
        }
    }

    @PostMapping("/getOrderDetail")
    public ResponseEntity<Map<String, Object>> getOrderDetail(@RequestBody PudaBackGoods request) {
        try {
            List<PudaBackGoods> details = service.getBackOrderDetail(request.getBackOrders());
            Map<String, Object> result = message("查询成功");
            result.put("status", 200);
            result.put("data", details);
            return ResponseEntity.ok(result);
        } catch (DataAccessException e) {
            logger.error("Puda back-order detail query failed: {}", e.getClass().getSimpleName());
            Map<String, Object> result = message("查询失败");
            result.put("status", 500);
            return ResponseEntity.status(500).body(result);
        }
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, Object>> verify(@RequestBody PudaBackGoods request) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (service.verifyBackOrder(request.getBackOrders())) {
                result.put("code", 200);
                result.put("message", "审核成功");
                return ResponseEntity.ok(result);
            }
        } catch (DataAccessException e) {
            logger.error("Puda back-order verification write failed: {}", e.getClass().getSimpleName());
        } catch (RuntimeException e) {
            logger.error("Puda back-order verification failed: {}", e.getClass().getSimpleName());
            result.put("code", 500);
            result.put("message", "服务器错误");
            return ResponseEntity.status(500).body(result);
        }
        result.put("code", 500);
        result.put("message", "审核失败");
        return ResponseEntity.status(500).body(result);
    }

    @GetMapping("/feishu/config")
    public ResponseEntity<?> feishuConfig() {
        Map<String, Object> result = new HashMap<>();
        result.put("enabled", feishuIdentity.isEnabled());
        // 兼容仍有缓存的旧页面：手动登记不再要求仓库授权码。
        result.put("manualMdmAuthRequired", false);
        if (feishuIdentity.isEnabled()) {
            result.put("appId", feishuIdentity.getAppId());
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }

    @PostMapping("/feishu/login")
    public ResponseEntity<?> feishuLogin(@RequestBody Map<String, String> request) {
        return ResponseEntity.ok(feishuIdentity.login(request.get("code")));
    }

    @PostMapping("/PdaCommit")
    public ResponseEntity<?> pdaCommit(@RequestBody PudaPdaRecord record,
                                       @RequestHeader(value = "X-Puda-Feishu-Token", required = false) String token) {
        // 飞书审批期间使用手填姓名；审批通过后打开飞书开关即可恢复身份识别。
        if (feishuIdentity.isEnabled()) {
            record.setOperator(feishuIdentity.requireName(token));
        }
        return ResponseEntity.ok(mdmRegistrationService.commit(record));
    }

    @PostMapping("/pdaCheck")
    public ResponseEntity<?> pdaCheck(@RequestBody PudaPdaRecord record) {
        return queryResult(service.pdaCheck(record));
    }

    @PostMapping("/pdaRing")
    public ResponseEntity<?> pdaRing(@RequestBody PudaPdaRecord record,
                                     @RequestHeader(value = "X-Puda-Feishu-Token", required = false) String token) {
        if (feishuIdentity.isEnabled()) {
            record.setOperator(feishuIdentity.requireName(token));
        }
        return ResponseEntity.ok(mdmRegistrationService.ring(record));
    }

    @PostMapping("/BagCommit")
    public ResponseEntity<?> bagCommit(@RequestBody PudaBagRecord record) {
        service.bagCommit(record);
        return ResponseEntity.ok(message("success"));
    }

    @PostMapping("/bagCheck")
    public ResponseEntity<?> bagCheck(@RequestBody PudaBagRecord record) {
        return queryResult(service.bagCheck(record));
    }

    @PostMapping("/newBagCheck")
    public ResponseEntity<?> newBagCheck(@RequestBody PudaBagRecord record) {
        return queryResult(service.newBagCheck(record));
    }

    @PostMapping("/bagDelete")
    public ResponseEntity<?> bagDelete(@RequestBody PudaBagDeleteRequest request) {
        service.bagDelete(request);
        return ResponseEntity.ok(message("success"));
    }

    @PostMapping("/bagGetName")
    public ResponseEntity<?> bagGetName(@RequestBody PudaBagName request) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 兼容旧打印页面：人员列表位于 message，不使用其他查询接口的 data 字段。
            result.put("message", service.bagGetName(request));
            result.put("type", "success");
            return ResponseEntity.ok(result);
        } catch (DataAccessException e) {
            logger.error("Puda bag personnel query failed: {}", e.getClass().getSimpleName());
            result.put("message", "人员查询失败，请稍后重试");
            result.put("type", "danger");
            return ResponseEntity.badRequest().body(result);
        }
    }

    @PostMapping("/generateBarcode")
    public ResponseEntity<Map<String, Object>> generateBarcode(@RequestBody PudaBagBarcodeRequest request) {
        long lastSequence = service.generateBarcode(request);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", Long.toString(lastSequence));
        return ResponseEntity.ok(result);
    }

    @PostMapping("/PdUpdateBagCode")
    public ResponseEntity<?> updateBagCode(@RequestBody PudaBagScan scan) {
        service.updateBagCode(scan);
        Map<String, Object> result = message("登记成功");
        result.put("type", "success");
        return ResponseEntity.ok(result);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> invalidRequest(IllegalArgumentException e) {
        Map<String, Object> result = message(e.getMessage());
        result.put("type", "error");
        return ResponseEntity.badRequest().body(result);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> feishuError(ResponseStatusException e) {
        Map<String, Object> result = message(e.getReason());
        result.put("type", "error");
        return ResponseEntity.status(e.getStatus()).body(result);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<?> databaseError(DataAccessException e) {
        logger.error("Puda database access failed: {}", e.getClass().getSimpleName());
        Map<String, Object> result = message("数据操作失败，请稍后重试");
        result.put("type", "error");
        return ResponseEntity.status(500).body(result);
    }

    private ResponseEntity<?> queryResult(List<?> records) {
        Map<String, Object> result = message("success");
        result.put("data", records);
        return ResponseEntity.ok(result);
    }

    private Map<String, Object> message(String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("message", message);
        return result;
    }
}
