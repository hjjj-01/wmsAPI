package org.example.controller;

import org.example.model.FnSku;
import org.example.model.Lend;
import org.example.service.FnSkuService;
import org.example.service.LendService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/api/fnSku")
public class FnSkuController {
    @Autowired private FnSkuService fnSkuService;
    /** 接口说明：借用物料；HTTP：POST /api/lend/borrow。 */
    @PostMapping("/fnChangeSku")
    public ResponseEntity<?> fnChangeSku(@RequestBody FnSku fnSku){
        Map<String,Object> response = new HashMap<>();
        try{
            List<FnSku> fnSku1 = fnSkuService.fnChangeSku(fnSku);
            response.put("code",200);
            response.put("data",fnSku1);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

}
