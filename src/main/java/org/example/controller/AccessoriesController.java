package org.example.controller;

import org.example.DTO.PickingListDTO;
import org.example.model.*;
import org.example.service.AccessoriesService;
import org.example.service.FeiShuPushService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Controller
@RequestMapping("/api/fl")
public class AccessoriesController {
    @Autowired
    private AccessoriesService accessoriesService;
    @Autowired
    private FeiShuPushService feiShuPushService;
    @Autowired
    private StringRedisTemplate redisTemplate;

    @PostMapping("/print/searchName")
    public ResponseEntity<?> searchName(@RequestBody String flName){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Accessories> accessories = accessoriesService.searchName(flName);
            response.put("code",200);
            response.put("data",accessories);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/print/searchCode")
    public ResponseEntity<?> searchCode(@RequestBody String flName){
        Map<String,Object> response = new HashMap<>();
        try{
            System.out.println(flName);
            String flCode = accessoriesService.searchCode(flName);
            response.put("code",200);
            response.put("data",flCode);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/pda/codetoName")
    public ResponseEntity<?> codetoName(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            String flName = accessoriesService.codetoName(accessories);
            response.put("code",200);
            response.put("data",flName);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/print/searchFabricInfo")
    public ResponseEntity<?> searchFabricInfo(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Fabric> fabricList = accessoriesService.searchFabricInfo(fabric);
            response.put("code",200);
            response.put("data",fabricList);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    public static class commitBoxDto{
        private ArrayList<Accessories> flList;
        private String createTime;
        private Integer materialType;

        public ArrayList<Accessories> getFlList() {
            return flList;
        }

        public void setFlList(ArrayList<Accessories> flList) {
            this.flList = flList;
        }

        public String getCreateTime() {
            return createTime;
        }

        public void setCreateTime(String createTime) {
            this.createTime = createTime;
        }

        public Integer getMaterialType() {
            return materialType;
        }

        public void setMaterialType(Integer materialType) {
            this.materialType = materialType;
        }
    }
    @PostMapping("/pda/commitBox")
    public ResponseEntity<?> commitBox(@RequestBody commitBoxDto commitBoxDto){
        Map<String,Object> response = new HashMap<>();
        try{
            String result = accessoriesService.commitBox(commitBoxDto.getFlList(), commitBoxDto.getCreateTime(), commitBoxDto.getMaterialType());
            if(result != null){
                response.put("code",200);
                response.put("message","提交成功");
                response.put("data",result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code",400);
                response.put("message","提交失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    //普通查询包裹记录
    @PostMapping("/print/searchBox")
    public ResponseEntity<?> searchBox(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Object> accessoriesList = accessoriesService.searchBox(accessories);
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
    //分页查询包裹记录
    @PostMapping("/searchBoxData")
    public ResponseEntity<?> searchBoxData(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String,Object> result = accessoriesService.searchBoxData(accessories);
            response.put("code",200);
            response.put("data",result);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/selectFlDetailList")
    public ResponseEntity<?> selectFlDetailList(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String,Object> accessoriesList = accessoriesService.selectFlDetailList(accessories);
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
    @PostMapping("/addFlDetail")
    public ResponseEntity<?> addFlDetail(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = accessoriesService.addFlDetail(accessories);
            if(result){
                response.put("code",200);
                response.put("message","添加成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("code", 400);
                response.put("message", "添加失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/Register")
    public ResponseEntity<?> Register(@RequestBody User user){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = accessoriesService.Register(user.getUserName(), user.getUserPwd(), user.getNickName(),user.getCreateTime());
            if(result){
                response.put("code",200);
                response.put("message","登录成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("code", 400);
                response.put("message", "登录失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody User user){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String , Object> result = accessoriesService.login(user.getUserName(), user.getUserPwd());
            if(!result.isEmpty()){
                response.put("code",200);
                response.put("message","登录成功");
                response.put("data",result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("code", 400);
                response.put("message", "登录失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    @PostMapping("/selectUserlList")
    public ResponseEntity<?> selectUserList(@RequestBody User user){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String,Object> userList = accessoriesService.selectUserList(user);
            response.put("code",200);
            response.put("data",userList);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    //查询装箱汇总
    @PostMapping("/checkBoxList")
    public ResponseEntity<?> checkBoxList(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String, Object> accessoriesList = accessoriesService.checkBoxList(accessories);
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
    //查询装箱明细
    @PostMapping("/checkBoxDetail")
    public ResponseEntity<?> checkBoxDetail(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Accessories> accessoriesDetail = accessoriesService.checkBoxDetail(accessories);
            response.put("code",200);
            response.put("data",accessoriesDetail);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/tuningWave")
    public ResponseEntity<?> tuningWave(@RequestBody TuningWave tuningWaveDto){
        Map<String,Object> response = new HashMap<>();
        try{
            accessoriesService.tuningWave(tuningWaveDto);
            response.put("code",200);
            response.put("message","操作成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    //查询调波单汇总
    @PostMapping("/tuningWaveList")
    public ResponseEntity<?> tuningWaveList(@RequestBody TuningWave tuningWave){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String, Object> accessoriesList = accessoriesService.tuningWaveList(tuningWave);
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
    //查询调拨单明细
    @PostMapping("/tuningWaveDetail")
    public ResponseEntity<?> tuningWaveDetail(@RequestBody  Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Accessories> accessoriesDetail = accessoriesService.tuningWaveDetail(accessories);
            response.put("code",200);
            response.put("data",accessoriesDetail);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }



    /// ////////////////////////////////面料///////////////////////////////
//    @PostMapping("/searchFabricName")
//    public ResponseEntity<?> searchFabricName(@RequestBody String fabricName){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            List<Fabric> fabrics = accessoriesService.searchFabricName(fabricName);
//            response.put("code",200);
//            response.put("data",fabrics);
//            return new ResponseEntity<>(response, HttpStatus.OK);
//        }catch (Exception e){
//            e.printStackTrace();
//            response.put("code",400);
//            response.put("message","服务器错误：" + e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
    @PostMapping("/print/searchFabricCode")
    public ResponseEntity<?> searchFabricCode(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        try{
            String FabricCode = accessoriesService.searchFabricCode(fabric);
            response.put("code",200);
            response.put("data",FabricCode);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/selectPositionList")
    public ResponseEntity<?> selectPositionList(@RequestBody Storage storage){
        Map<String,Object> response = new HashMap<>();
        try {
            Map<String,Object> storageList = accessoriesService.selectPositionList(storage);
            response.put("code", 200);
            response.put("data", storageList);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message","服务器错误");
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/deleteBoxDetail")
    public ResponseEntity<?> deleteBoxDetail(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            accessoriesService.deleteBoxDetail(accessories);
            response.put("code", 200);
            response.put("message", "操作成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch(Exception e){
            response.put("code",400);
            response.put("message","服务器错误");
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    //辅料上架
    @PostMapping("/pda/accessoriesShelving")
    public ResponseEntity<?> accessoriesShelving(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        String lockKey = "lock:accessoriesShelving:" + accessories.getFlCode()+accessories.getStorageCode()+accessories.getCreateTime();
        try {
            // 加锁 3秒过期,如果存在则说明有其他请求正在操作,则返回false，否则插入并返回true
            Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 3, TimeUnit.SECONDS);
            // 如果返回false,说明有其他请求正在操作,则返回错误
            if (locked == null || !locked) {
                response.put("code", 400);
                response.put("message", "操作过于频繁，请稍后重试");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            boolean result = accessoriesService.accessoriesShelving(accessories);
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
    //辅料下架
    @PostMapping("/pda/accessoriesDelist")
    public ResponseEntity<?> accessoriesDelist(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.accessoriesDelist(accessories);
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
    //面料上架
    @PostMapping("/pda/fabricShelving")
    public ResponseEntity<?> fabricShelving(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.fabricShelving(fabric);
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
    //跺脚架上架
    @PostMapping("/pda/fabricBoxShelving")
    public ResponseEntity<?> fabricBoxShelving(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.fabricBoxShelving(fabric);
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
    //面料下架
    @PostMapping("/pda/fabricDelist")
    public ResponseEntity<?> fabricDelist(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.fabricDelist(fabric);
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
    //面料重量更新
    @PostMapping("/pda/fabricUpdate")
    public ResponseEntity<?> fabricUpdate(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.fabricUpdate(fabric);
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
    //查询库存数据
    @PostMapping("/searchInventoryData")
    public ResponseEntity<?> searchInventoryData(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            Map<String,Object> list = accessoriesService.searchInventoryData(accessories);
            response.put("code", 200);
            response.put("data", list);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }


    //建立拣货单
    @PostMapping("/addPickingList")
    public ResponseEntity<?> addPickingList(@RequestBody PickingListDTO pickingListDTO){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.addPickingList(pickingListDTO);
            if(result){
                response.put("code", 200);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误");
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    //获取拣货单列表
    @PostMapping("/getPickingList")
    public ResponseEntity<?> getPickingList(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            Map<String,Object> result = accessoriesService.getPickingList(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误");
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    //获取拣货单详情
    @PostMapping("/getPickingDetail")
    public ResponseEntity<?> getPickingDetail(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            List<Accessories> result = accessoriesService.getPickingDetail(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e) {
            e.printStackTrace();
            response.put("code", 400);
            response.put("message", "服务器错误");
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/pda/pickOrder")
    public ResponseEntity<?> pickOrder(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            String result = accessoriesService.pickOrder(accessories);
            if(result != null){
                response.put("code", 200);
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
    @PostMapping("/deleteFlBase")
    public ResponseEntity<?> deleteFlBase(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.deleteFlBase(accessories);
            if(result){
                response.put("code", 200);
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
    @PostMapping("/updateFlBase")
    public ResponseEntity<?> updateFlBase(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.updateFlBase(accessories);
            if(result){
                response.put("code", 200);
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
    //获取入库单信息
    @PostMapping("/getStorageOrderList")
    public ResponseEntity<?> getStorageOrderList(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            Map<String,Object> result = accessoriesService.getStorageOrderList(accessories);
            if(result != null){
                response.put("code", 200);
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
    //上架完成拍照
    @PostMapping("/inStorageCodeComplete")
    public ResponseEntity<?> inStorageCodeComplete(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.inStorageCodeComplete(accessories);
            if(result){
                response.put("code", 200);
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
    @PostMapping("/getStorageOrderDetail")
    public ResponseEntity<?> getStorageOrderDetail(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {

            List<Accessories> result = accessoriesService.getStorageOrderDetail(accessories);
            if(result != null){
                response.put("code", 200);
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
    //已入中台按钮
    @PostMapping("/completeToZT")
    public ResponseEntity<?> completeToZT(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.completeToZT(accessories);
            if(result){
                response.put("code", 200);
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
    @PostMapping("/remind")
    public ResponseEntity<?> remind(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            String context = accessories.getInStorageCode() +" -- 此订单已完成上架,请对应人员在中台完成入库！";
            feiShuPushService.sendFlNoToZT(context);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            e.printStackTrace();
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    //新增入库单
    @PostMapping("/addInStorageCode")
    public ResponseEntity<?> addInStorageCode(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.addInStorageCode(accessories);
            if(result){
                response.put("code", 200);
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
    //入库异常提报
    @PostMapping("/reportException")
    public ResponseEntity<?> reportException(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.reportException(accessories);
            if(result){
                response.put("code", 200);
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
    //查询异常数据
    @PostMapping("/selectExceptionList")
    public ResponseEntity<?> selectExceptionList(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {

            Map<String,Object>  result = accessoriesService.selectExceptionList(accessories);
            if(result != null){
                response.put("code", 200);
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
    //异常解决方案
    @PostMapping("/updateException")
    public ResponseEntity<?> updateException(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.updateException(accessories);
            if(result){
                response.put("code", 200);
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
    //删除异常
    @PostMapping("/deleteException")
    public ResponseEntity<?> deleteException(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.deleteException(accessories);
            if(result){
                response.put("code", 200);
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
    //新增来源单
    @PostMapping("/addSourceOrder")
    public ResponseEntity<?> addSourceOrder(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.addSourceOrder(originOrder);
            if(result){
                response.put("code", 200);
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
    //查询来源单列表
    @PostMapping("/getSourceOrderList")
    public ResponseEntity<?> getSourceOrderList(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {

            Map<String,Object>  result = accessoriesService.getSourceOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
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
    //获取来源单详情
    @PostMapping("/getSourceOrderDetail")
    public ResponseEntity<?> getSourceOrderDetail(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {

            List<Accessories> result = accessoriesService.getSourceOrderDetail(originOrder);
            if(result != null){
                response.put("code", 200);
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
    //生成出库单
    @PostMapping("/generateOutOrder")
    public ResponseEntity<?> generateOutOrder(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.generateOutOrder(originOrder);
            if(result){
                response.put("code", 200);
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
    //查询出库单
    @PostMapping("/getOutStorageOrderList")
    public ResponseEntity<?> getOutStorageOrderList(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {

            Map<String,Object>  result = accessoriesService.getOutStorageOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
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
    //查询出库单详细
    @PostMapping("/getOutStorageOrderDetail")
    public ResponseEntity<?> getOutStorageOrderDetail(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            List<Accessories> result = accessoriesService.getOutStorageOrderDetail(originOrder);
            if(result != null){
                response.put("code", 200);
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
    //验证库存
    @PostMapping("/validateStock")
    public ResponseEntity<?> validateStock(@RequestBody List<Accessories> accessoriesList){
        Map<String,Object> response = new HashMap<>();
        try {
            List<Accessories> result = accessoriesService.validateStock(accessoriesList);
            if(result != null){
                response.put("code", 200);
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
    //创建拣货单
    @PostMapping("/createPickingOrder")
    public ResponseEntity<?> createPickingOrder(@RequestBody List<Accessories> accessoriesList){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.createPickingOrder(accessoriesList);
            if(result){
                response.put("code", 200);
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
    //查询拣货单
    @PostMapping("/getPickingOrderList")
    public ResponseEntity<?> getPickingOrderList(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {

            Map<String,Object>  result = accessoriesService.getPickingOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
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
    @PostMapping("/getPickingOrderDetail")
    public ResponseEntity<?> getPickingOrderDetailList(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {

            List<Accessories>  result = accessoriesService.getPickingOrderDetailList(originOrder);
            if(result != null){
                response.put("code", 200);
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
    @PostMapping("/assignPickingOrder")
    public ResponseEntity<?> assignPickingOrder(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.assignPickingOrder(originOrder);
            if(result){
                response.put("code", 200);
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
    @PostMapping("/pda/getPickingOrderByUserId")
    public ResponseEntity<?> getPickingOrderByUserId(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            List<OriginOrder> result = accessoriesService.getPickingOrderByUserId(originOrder);
            if(result != null){
                response.put("code", 200);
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
    @PostMapping("/pda/submitPickingItem")
    public ResponseEntity<?> submitPickingItem(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.submitPickingItem(accessories);
            if(result){
                response.put("code", 200);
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
    //完成拣货单
    @PostMapping("/pda/completePickingOrder")
    public ResponseEntity<?> completePickingOrder(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.completePickingOrder(accessories);
            if(result){
                response.put("code", 200);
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
    //查看拣货完成的拣货单
    @PostMapping("/getCollectOrderList")
    public ResponseEntity<?> getCollectOrderList(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            Map<String,Object>  result = accessoriesService.getCollectOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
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
    @PostMapping("/pda/pickingBindStorage")
    public ResponseEntity<?> pickingBindStorage(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.PickingbindStorage(accessories);
            if(result){
                response.put("code", 200);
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
    @PostMapping("/createShipOrder")
    public ResponseEntity<?> createShipOrder(@RequestBody List<Accessories> accessoriesList){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.createShipOrder(accessoriesList);
            if(result){
                response.put("code", 200);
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
    @PostMapping("/getDeliveryOrderList")
    public ResponseEntity<?> getDeliveryOrderList(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            Map<String,Object>  result = accessoriesService.getDeliveryOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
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
    //pda查询发货单的详情
    @PostMapping("/pda/getCollectOrderList")
    public ResponseEntity<?> pdaGetCollectOrderList(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            List<OriginOrder>  result = accessoriesService.pdaGetCollectOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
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
    //pda绑定暂存区
    @PostMapping("/pda/bindStorageForDelivery")
    public ResponseEntity<?> bindStorageForDelivery(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.bindStorageForDelivery(accessories);
            if(result){
                response.put("code", 200);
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
    //pda验证发货单
    @PostMapping("/pda/verifyShipOrder")
    public ResponseEntity<?> verifyShipOrder(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.verifyShipOrder(originOrder);
            if(result){
                response.put("code", 200);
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
    //发货
    @PostMapping("/pda/delivery")
    public ResponseEntity<?> delivery(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.delivery(originOrder);
            if(result){
                response.put("code", 200);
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
    //pda拣货报缺
    @PostMapping("/pda/submitShortage")
    public ResponseEntity<?> submitShortage(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.submitShortage(accessories);
            if(result){
                response.put("code", 200);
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
    //提交发货单号
    @PostMapping("/confirmLogisticsCode")
    public ResponseEntity<?> confirmLogisticsCode(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.confirmLogisticsCode(originOrder);
            if(result){
                response.put("code", 200);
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
    @PostMapping("/getPickingStatus")
    public ResponseEntity<?> getPickingStatus(@RequestBody List<Accessories> accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            List<Object>  result = accessoriesService.getPickingStatus(accessories);
            if(result != null){
                response.put("code", 200);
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
    //改单
    @PostMapping("/editSourceOrderItem")
    public ResponseEntity<?> editSourceOrderItem(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.editSourceOrderItem(accessories);
            if(result){
                response.put("code", 200);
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
    //新增库位
    @PostMapping("/addStorage")
    public ResponseEntity<?> addStorage(@RequestBody Storage storage){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.addStorage(storage);
            if(result){
                response.put("code", 200);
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
    //作废来源单
    @PostMapping("/deleteSourceOrder")
    public ResponseEntity<?> deleteSourceOrder(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.deleteSourceOrder(originOrder);
            if(result){
                response.put("code", 200);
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
    @PostMapping("/getInventoryFlow")
    public ResponseEntity<?> getInventoryFlow(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            Map<String,Object>  result = accessoriesService.getInventoryFlow(accessories);
            if(result != null){
                response.put("code", 200);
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
    //解冻
    @PostMapping("/unfreezeInventory")
    public ResponseEntity<?> unfreezeInventory(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.unfreezeInventory(accessories);
            if(result){
                response.put("code", 200);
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
    //作废拣货单
    @PostMapping("/voidPickingOrder")
    public ResponseEntity<?> voidPickingOrder(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.voidPickingOrder(originOrder);
            if(result){
                response.put("code", 200);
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
    //重新分配库位（为空库位拣货明细重新分配库位并占用库存）
    @PostMapping("/reassignPickingItemStorage")
    public ResponseEntity<?> reassignPickingItemStorage(@RequestBody List<Accessories> items){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.reassignPickingItemStorage(items);
            if(result){
                response.put("code", 200);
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

    @PostMapping("/getDeliveryOrderDetail")
    public ResponseEntity<?> getDeliveryOrderDetail(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            Map<String,Object>  result = accessoriesService.getDeliveryOrderDetail(accessories);
            if(result != null){
                response.put("code", 200);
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

    //验证来源单辅料编码
    @PostMapping("/validateSourceOrder")
    public ResponseEntity<?> validateSourceOrder(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean  result = accessoriesService.validateSourceOrder(accessories);
            if(result){
                response.put("code", 200);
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


}
