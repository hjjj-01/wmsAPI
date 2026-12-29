package org.example.controller;
import org.example.model.Wps;
import org.example.service.WpsService;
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
@RequestMapping("/api/wps")
public class WpsController {
    @Autowired
    private WpsService wpsService;
    /** 接口说明：上传WPS数据；HTTP：POST /api/wps/upload。 */
    @PostMapping("/upload")
    public ResponseEntity<?> upload(@RequestBody Wps wps){
        Map<String, Object> response = new HashMap<>();
        try {
            boolean result = wpsService.upload(wps);
            if (result){
                response.put("message", "success");
                response.put("code", 200);
                return ResponseEntity.ok(response);
            }else {
                response.put("message", "failed");
                response.put("code", 400);
                return ResponseEntity.badRequest().body(response);
            }
        }catch (Exception e){
            e.printStackTrace();
            response.put("message", e.getMessage());
            response.put("code", 500);
            return ResponseEntity.badRequest().body(response);
        }
    }
//    @PostMapping("/download")
//    public ResponseEntity<?> download(@RequestBody Wps wps){
//        Map<String, Object> response = new HashMap<>();
//        try {
//            List<Wps> result = wpsService.download(wps);
//            if (!result.isEmpty()){
//                response.put("message", "success");
//                response.put("code", 200);
//                response.put("data", result);
//                return ResponseEntity.ok(response);
//            }else {
//                response.put("message", "failed");
//                response.put("code", 400);
//                return ResponseEntity.badRequest().body(response);
//            }
//        }catch (Exception e){
//            e.printStackTrace();
//            response.put("message", e.getMessage());
//            response.put("code", 500);
//            return ResponseEntity.badRequest().body(response);
//        }
//    }
}
