package org.example.controller;

import org.example.model.Baling;
import org.example.service.BalingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/api/baling")
public class BalingController {
    @Autowired
    private BalingService balingService;
    @PostMapping("/selectAccessorieslList")
    public ResponseEntity<?> selectAccessorieslList(@RequestBody Baling baling){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Baling> accessoriesList = balingService.selectAccessorieslList(baling);
            response.put("code",200);
            response.put("data",accessoriesList);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/selectDeviceList")
    public ResponseEntity<?> selectDeviceList(@RequestBody Baling baling){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Baling> deviceList = balingService.selectDeviceList(baling);
            response.put("code",200);
            response.put("data",deviceList);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/addRepairRecord")
    public ResponseEntity<?> addRepairRecord(@RequestBody Baling baling){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = balingService.addRepairRecord(baling);
            if(result){
                response.put("message","添加成功");
                response.put("code",200);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("message","添加失败");
                response.put("code",400);
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/selectRepairRecordList")
    public ResponseEntity<?> selectRepairRecordList(@RequestBody Baling baling){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String,Object> deviceList = balingService.selectRepairRecordList(baling);
            response.put("code",200);
            response.put("data",deviceList);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/addAccessoriesStorage")
    public ResponseEntity<?> addAccessoriesStorage(@RequestBody Baling baling){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = balingService.addAccessoriesStorage(baling);
            if(result){
                response.put("message","添加成功");
                response.put("code",200);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("message","添加失败");
                response.put("code",400);
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/addAccessoriesType")
    public ResponseEntity<?> addAccessoriesType(@RequestBody Baling baling){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = balingService.addAccessoriesType(baling);
            if(result){
                response.put("message","添加成功");
                response.put("code",200);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("message","添加失败");
                response.put("code",400);
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/editDevice")
    public ResponseEntity<?> editDevice(@RequestBody Baling baling){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = balingService.editDevice(baling);
            if(result){
                response.put("message","修改成功");
                response.put("code",200);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("message","修改失败");
                response.put("code",400);
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/updateRepairRecord")
    public ResponseEntity<?> updateRepairRecord(@RequestBody Baling baling){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = balingService.updateRepairRecord(baling);
            if(result){
                response.put("message","修改成功");
                response.put("code",200);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("message","修改失败");
                response.put("code",400);
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/updateAccessoriesStorage")
    public ResponseEntity<?> updateAccessoriesStorage(@RequestBody Baling baling){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = balingService.updateAccessoriesStorage(baling);
            if(result){
                response.put("message","修改成功");
                response.put("code",200);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("message","修改失败");
                response.put("code",400);
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/batchAddMachine")
    public ResponseEntity<?> batchAddMachine(@RequestBody List<Baling> balingList){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = balingService.batchAddMachine(balingList);
            if (result) {
                response.put("message", "添加成功");
                response.put("code", 200);
                return new ResponseEntity<>(response, HttpStatus.OK);
            } else{
                response.put("message", "添加失败");
                response.put("code", 400);
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch(Exception e){
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }

    }
}
