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
@RequestMapping("/api/storageRecord111")
public class StorageRecordController_copy {
    @Autowired
    private StorageRecordService storageRecordService;
//    @PostMapping("/storageRegister")
//    public ResponseEntity<?> storageRegister(@RequestBody  StorageRecord storageRecord){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            boolean result = storageRecordService.storageRegister(storageRecord);
//            response.put("message","success");
//            response.put("code",200);
//            return ResponseEntity.ok(response);
//        }catch (Exception e){
//            e.printStackTrace();
//            response.put("message",e.getMessage());
//            response.put("code",500);
//            return ResponseEntity.ok(response);
//        }
//    }
//    @PostMapping("/searchOrder")
//    public ResponseEntity<?> searchOrder(@RequestBody  StorageRecord storageRecord){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            List<StorageRecord> storageList = storageRecordService.searchOrder(storageRecord);
//            response.put("data",storageList);
//            response.put("code",200);
//            return ResponseEntity.ok(response);
//        }catch (Exception e) {
//            e.printStackTrace();
//            response.put("message", e.getMessage());
//            response.put("code", 500);
//            return ResponseEntity.ok(response);
//        }
//    }
//    @PostMapping("/transfer")
//    public ResponseEntity<?> transfer(@RequestBody  StorageRecord storageRecord){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            boolean result = storageRecordService.transfer(storageRecord);
//            response.put("message","success");
//            response.put("code",200);
//            return ResponseEntity.ok(response);
//        }catch (Exception e){
//            e.printStackTrace();
//            response.put("message",e.getMessage());
//            response.put("code",500);
//            return ResponseEntity.ok(response);
//        }
//    }
//    @PostMapping("/searchRecordList")
//    public ResponseEntity<?> searchRecordList(@RequestBody  StorageRecord storageRecord){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            Map<String,Object> storageList = storageRecordService.searchRecordList(storageRecord);
//            response.put("data",storageList);
//            response.put("code",200);
//            return ResponseEntity.ok(response);
//        }catch (Exception e) {
//            e.printStackTrace();
//            response.put("message", e.getMessage());
//            response.put("code", 500);
//            return ResponseEntity.ok(response);
//        }
//    }



/////////////////////////////    sevice中的代码      //////////////////////////////////
    //    public boolean storageRegister(StorageRecord storageRecord){
//        return storageRecordRepository.storageRegister(storageRecord) > 0;
//    }
//    public List<StorageRecord> searchOrder(StorageRecord storageRecord){
//        return storageRecordRepository.searchOrder(storageRecord);
//    }
//    public boolean transfer(StorageRecord storageRecord){
//        return storageRecordRepository.transfer(storageRecord) > 0;
//    }
//    public Map<String,Object> searchRecordList(StorageRecord storageRecord){
//        int offset = (storageRecord.getPageNum() - 1) * storageRecord.getPageSize();
//        return storageRecordRepository.searchRecordList(storageRecord,offset);
//    }
}
