package org.example.controller;

import org.example.model.RegisterSetRecord;
import org.example.service.RegisterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/register")
public class RegisterController {
    @Autowired
    private RegisterService registerService;

    /** 接口说明：登记设置记录；HTTP：POST /api/register/registerSetRecord。 */
    @PostMapping("/registerSetRecord")
    public ResponseEntity<?> registerSetRecord(@RequestBody RegisterSetRecord registerSetRecord) {
        Map<String, Object> response = new HashMap<>();
        try {
            boolean result = registerService.registerSetRecord(registerSetRecord);
            if (result) {
                response.put("message", "登记成功");
                response.put("code", 200);
                return ResponseEntity.ok(response);
            }

            response.put("message", "登记失败");
            response.put("code", 400);
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("message", "服务器错误：" + e.getMessage());
            response.put("code", 500);
            return ResponseEntity.badRequest().body(response);
        }
    }

    /** 接口说明：查询登记设置记录列表；HTTP：POST /api/register/searchRegisterSetRecordList。 */
    @PostMapping("/searchRegisterSetRecordList")
    public ResponseEntity<?> searchRegisterSetRecordList(@RequestBody RegisterSetRecord registerSetRecord) {
        Map<String, Object> response = new HashMap<>();
        try {
            Map<String, Object> result = registerService.searchRegisterSetRecordList(registerSetRecord);
            response.put("data", result);
            response.put("code", 200);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("message", "服务器错误：" + e.getMessage());
            response.put("code", 500);
            return ResponseEntity.badRequest().body(response);
        }
    }
}
