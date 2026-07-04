package org.example.controller;

import org.example.model.Accessories;
import org.example.model.Lend;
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
@RequestMapping("/api/lend")
public class LendController {
    @Autowired private LendService lendService;
    @PostMapping("/borrow")
    public ResponseEntity<?> borrow(@RequestBody Lend lend){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean accessories = lendService.borrow(lend);
            response.put("code",200);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    //出库领用登记
    @PostMapping("/outBorrow")
    public ResponseEntity<?> outBorrow(@RequestBody Lend lend){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean accessories = lendService.outBorrow(lend);
            response.put("code",200);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    //金霞
    @PostMapping("/getRecordList")
    public ResponseEntity<?> getRecordList(@RequestBody Lend lend){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Lend> lendList = lendService.getRecordList(lend);
            response.put("code",200);
            response.put("data",lendList);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    //出库领用登记
    @PostMapping("/getOutRecordList")
    public ResponseEntity<?> getOutRecordList(@RequestBody Lend lend){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Lend> lendList = lendService.getOutRecordList(lend);
            response.put("code",200);
            response.put("data",lendList);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/return")
    public ResponseEntity<?> returnLend(@RequestBody Lend lend){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean accessories = lendService.returnLend(lend);
            response.put("code",200);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/outReturn")
    public ResponseEntity<?> outReturn(@RequestBody Lend lend){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean accessories = lendService.outReturnLend(lend);
            response.put("code",200);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/admin/getRecordList")
    public ResponseEntity<?> adminGetRecordList(@RequestBody Lend lend){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String,Object> lendList = lendService.adminGetRecordList(lend);
            response.put("code",200);
            response.put("data",lendList);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    //出库主页面查询
    @PostMapping("/admin/getOutRecordList")
    public ResponseEntity<?> adminGetOutRecordList(@RequestBody Lend lend){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String,Object> lendList = lendService.admingetOutRecordList(lend);
            response.put("code",200);
            response.put("data",lendList);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
}
