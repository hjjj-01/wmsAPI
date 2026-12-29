package org.example.controller;


import org.example.model.Repack;
import org.example.service.RepackService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/api/repack")
public class RepackController {
    @Autowired
    private RepackService repackService;

    /** 接口说明：校验重包信息；HTTP：POST /api/repack/verify。 */
    @PostMapping("/verify")
    public ResponseEntity<?> verify(@RequestBody Repack repack){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = repackService.verify(repack);
            if(result){
                response.put("code", 200);
                response.put("message", "操作成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    /** 接口说明：查询重包记录；HTTP：POST /api/repack/selectRecord。 */
    @PostMapping("/selectRecord")
    public ResponseEntity<?> selectRecord(@RequestBody Repack repack){
        Map<String,Object> response = new HashMap<>();
        try {
            Map<String,Object> result = repackService.selectRecord(repack);
            if(result != null){
                response.put("code", 200);
                response.put("message", "查询成功");
                response.put("data", result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：完成重包校验；HTTP：POST /api/repack/completeVerify。 */
    @PostMapping("/completeVerify")
    public ResponseEntity<?> completeVerify(@RequestBody Repack repack){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = repackService.completeVerify(repack);
            if(result){
                response.put("code", 200);
                response.put("message", "操作成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
}
