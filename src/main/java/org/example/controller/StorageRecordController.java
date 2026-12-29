package org.example.controller;

import org.example.model.StorageRecord;
import org.example.service.StorageRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/storageRecord")
public class StorageRecordController {
    @Autowired
    private StorageRecordService storageRecordService;

    /** 接口说明：查询来源订单；HTTP：POST /api/storageRecord/getOriginOrder。 */
    @PostMapping("/getOriginOrder")
    public ResponseEntity<Map<String, Object>> getOriginOrder(@RequestBody StorageRecord storageRecord) {
        Map<String,Object> response = new HashMap<>();
        try{
            String originOrder = storageRecordService.getOriginOrder(storageRecord);
            response.put("data",originOrder);
            response.put("code",200);
            return ResponseEntity.ok(response);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("message", e.getMessage());
            response.put("code", 500);
            return ResponseEntity.ok(response);
        }
    }
    /** 接口说明：保存入库记录；HTTP：POST /api/storageRecord/storageRecordSave。 */
    @PostMapping("/storageRecordSave")
    public ResponseEntity<Map<String, Object>> storageRecordSave(@RequestBody StorageRecord storageRecord) {
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = storageRecordService.storageRecordSave(storageRecord);
            response.put("data",result);
            response.put("code",200);
            return ResponseEntity.ok(response);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("message", e.getMessage());
            response.put("code", 500);
            return ResponseEntity.ok(response);
        }
    }
    /** 接口说明：查询入库记录列表；HTTP：POST /api/storageRecord/storageRecordList。 */
    @PostMapping("/storageRecordList")
    public ResponseEntity<Map<String, Object>> storageRecordList(@RequestBody StorageRecord storageRecord) {
        Map<String,Object> response = new HashMap<>();
        try{
            List<StorageRecord> storageRecordList = storageRecordService.storageRecordList(storageRecord);
            response.put("data",storageRecordList);
            response.put("code",200);
            return ResponseEntity.ok(response);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("message", e.getMessage());
            response.put("code", 500);
            return ResponseEntity.ok(response);
        }
    }
    /** 接口说明：保存移库记录；HTTP：POST /api/storageRecord/storageMoveSave。 */
    @PostMapping("/storageMoveSave")
    public ResponseEntity<Map<String, Object>> storageMoveSave(@RequestBody StorageRecord storageRecord) {
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = storageRecordService.storageMoveSave(storageRecord);
            response.put("code",200);
            return ResponseEntity.ok(response);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("message", e.getMessage());
            response.put("code", 500);
            return ResponseEntity.ok(response);
        }
    }
    /** 接口说明：获取有效令牌；HTTP：POST /api/storageRecord/getValidToken。 */
    @PostMapping("/getValidToken")
    public ResponseEntity<Map<String, Object>> getValidToken() {
        Map<String,Object> response = new HashMap<>();
        try{
            String result = storageRecordService.getValidToken();
            response.put("code",200);
            response.put("data",result);
            return ResponseEntity.ok(response);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("message", e.getMessage());
            response.put("code", 500);
            return ResponseEntity.ok(response);
        }
    }
}
