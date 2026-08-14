package org.example.controller;

import org.example.DTO.PickingListDTO;
import org.example.model.*;
import org.example.service.AccessoriesService;
import org.example.service.FeiShuPushService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Controller
@RequestMapping("/api/fl")
public class AccessoriesController {
    private static final Logger logger = LoggerFactory.getLogger(AccessoriesController.class);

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
            logger.info("[/print/searchName] 请求参数: {}", flName);
            List<Accessories> accessories = accessoriesService.searchName(flName);
            response.put("code",200);
            response.put("data",accessories);
            logger.info("[/print/searchName] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/print/searchName] 执行异常: {}", e);
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/print/searchCode")
    public ResponseEntity<?> searchCode(@RequestBody String flName){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/print/searchCode] 请求参数: {}", flName);
            logger.info("[/print/searchCode] {}", flName);
            String flCode = accessoriesService.searchCode(flName);
            response.put("code",200);
            response.put("data",flCode);
            logger.info("[/print/searchCode] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/print/searchCode] 执行异常: {}", e);
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/pda/codetoName")
    public ResponseEntity<?> codetoName(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/pda/codetoName] 请求参数: {}", accessories);
            String flName = accessoriesService.codetoName(accessories);
            response.put("code",200);
            response.put("data",flName);
            logger.info("[/pda/codetoName] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            logger.error("[/pda/codetoName] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/print/searchFabricInfo")
    public ResponseEntity<?> searchFabricInfo(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/print/searchFabricInfo] 请求参数: {}", fabric);
            List<Fabric> fabricList = accessoriesService.searchFabricInfo(fabric);
            response.put("code",200);
            response.put("data",fabricList);
            logger.info("[/print/searchFabricInfo] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            logger.error("[/print/searchFabricInfo] 执行异常: {}", e);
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
            logger.info("[/pda/commitBox] 请求参数: {}", commitBoxDto);
            String result = accessoriesService.commitBox(commitBoxDto.getFlList(), commitBoxDto.getCreateTime(), commitBoxDto.getMaterialType());
            if(result != null){
                response.put("code",200);
                response.put("message","提交成功");
                response.put("data",result);
            logger.info("[/pda/commitBox] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code",400);
                response.put("message","提交失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/commitBox] 执行异常: {}", e);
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
            logger.info("[/print/searchBox] 请求参数: {}", accessories);
            List<Object> accessoriesList = accessoriesService.searchBox(accessories);
            response.put("code",200);
            response.put("data",accessoriesList);
            logger.info("[/print/searchBox] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/print/searchBox] 执行异常: {}", e);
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
            logger.info("[/searchBoxData] 请求参数: {}", accessories);
            Map<String,Object> result = accessoriesService.searchBoxData(accessories);
            response.put("code",200);
            response.put("data",result);
            logger.info("[/searchBoxData] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/searchBoxData] 执行异常: {}", e);
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/selectFlDetailList")
    public ResponseEntity<?> selectFlDetailList(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/selectFlDetailList] 请求参数: {}", accessories);
            Map<String,Object> accessoriesList = accessoriesService.selectFlDetailList(accessories);
            response.put("code",200);
            response.put("data",accessoriesList);
            logger.info("[/selectFlDetailList] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/selectFlDetailList] 执行异常: {}", e);
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    //pda盘点查询辅料编码
    @PostMapping("/selectFlDetailListStockTask")
    public ResponseEntity<?> selectFlDetailListStockTask(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/selectFlDetailListStockTask] 请求参数: {}", accessories);
            Map<String,Object> accessoriesList = accessoriesService.selectFlDetailListStockTask(accessories);
            response.put("code",200);
            response.put("data",accessoriesList);
            logger.info("[/selectFlDetailListStockTask] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/selectFlDetailListStockTask] 执行异常: {}", e);
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    @PostMapping("/addFlDetail")
    public ResponseEntity<?> addFlDetail(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/addFlDetail] 请求参数: {}", accessories);
            boolean result = accessoriesService.addFlDetail(accessories);
            if(result){
                response.put("code",200);
                response.put("message","添加成功");
            logger.info("[/addFlDetail] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("code", 400);
                response.put("message", "添加失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/addFlDetail] 执行异常: {}", e);
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/Register")
    // 权限控制：用户管理新增用户需要 system/fl 用户管理权限之一。
    @PreAuthorize("hasAnyAuthority('fl:user:create','system:user:create')")
    public ResponseEntity<?> Register(@RequestBody User user){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/Register] 请求参数: {}", user);
            boolean result = accessoriesService.Register(user.getUserName(), user.getUserPwd(), user.getNickName(),user.getCreateTime());
            if(result){
                response.put("code",200);
                response.put("message","登录成功");
            logger.info("[/Register] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("code", 400);
                response.put("message", "登录失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/Register] 执行异常: {}", e);
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody User user){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/login] 请求参数: {}", user);
            Map<String , Object> result = accessoriesService.login(user.getUserName(), user.getUserPwd());
            if(!result.isEmpty()){
                response.put("code",200);
                response.put("message","登录成功");
                response.put("data",result);
            logger.info("[/login] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("code", 400);
                response.put("message", "登录失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/login] 执行异常: {}", e);
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    @PostMapping("/selectUserlList")
    // 权限控制：用户列表查询需要 system/fl 用户管理权限之一。
    @PreAuthorize("hasAnyAuthority('fl:user:list','system:user:list')")
    public ResponseEntity<?> selectUserList(@RequestBody User user){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/selectUserlList] 请求参数: {}", user);
            Map<String,Object> userList = accessoriesService.selectUserList(user);
            response.put("code",200);
            response.put("data",userList);
            logger.info("[/selectUserlList] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/selectUserlList] 执行异常: {}", e);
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
            logger.info("[/checkBoxList] 请求参数: {}", accessories);
            Map<String, Object> accessoriesList = accessoriesService.checkBoxList(accessories);
            response.put("code",200);
            response.put("data",accessoriesList);
            logger.info("[/checkBoxList] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/checkBoxList] 执行异常: {}", e);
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
            logger.info("[/checkBoxDetail] 请求参数: {}", accessories);
            List<Accessories> accessoriesDetail = accessoriesService.checkBoxDetail(accessories);
            response.put("code",200);
            response.put("data",accessoriesDetail);
            logger.info("[/checkBoxDetail] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            logger.error("[/checkBoxDetail] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/tuningWave")
    public ResponseEntity<?> tuningWave(@RequestBody TuningWave tuningWaveDto){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/tuningWave] 请求参数: {}", tuningWaveDto);
            accessoriesService.tuningWave(tuningWaveDto);
            response.put("code",200);
            response.put("message","操作成功");
            logger.info("[/tuningWave] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            logger.error("[/tuningWave] 执行异常: {}", e);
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
            logger.info("[/tuningWaveList] 请求参数: {}", tuningWave);
            Map<String, Object> accessoriesList = accessoriesService.tuningWaveList(tuningWave);
            response.put("code",200);
            response.put("data",accessoriesList);
            logger.info("[/tuningWaveList] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/tuningWaveList] 执行异常: {}", e);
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
            logger.info("[/tuningWaveDetail] 请求参数: {}", accessories);
            List<Accessories> accessoriesDetail = accessoriesService.tuningWaveDetail(accessories);
            response.put("code",200);
            response.put("data",accessoriesDetail);
            logger.info("[/tuningWaveDetail] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            logger.error("[/tuningWaveDetail] 执行异常: {}", e);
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
//            logger.info("[/tuningWaveDetail] 执行成功");
//            return new ResponseEntity<>(response, HttpStatus.OK);
//        }catch (Exception e){
//logger.error("[/tuningWaveDetail] 执行异常: {}", e);
//            response.put("code",400);
//            response.put("message","服务器错误：" + e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
    @PostMapping("/print/searchFabricCode")
    public ResponseEntity<?> searchFabricCode(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/print/searchFabricCode] 请求参数: {}", fabric);
            String FabricCode = accessoriesService.searchFabricCode(fabric);
            response.put("code",200);
            response.put("data",FabricCode);
            logger.info("[/print/searchFabricCode] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/print/searchFabricCode] 执行异常: {}", e);
            response.put("code",400);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/selectPositionList")
    public ResponseEntity<?> selectPositionList(@RequestBody Storage storage){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/selectPositionList] 请求参数: {}", storage);
            Map<String,Object> storageList = accessoriesService.selectPositionList(storage);
            response.put("code", 200);
            response.put("data", storageList);
            logger.info("[/selectPositionList] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/selectPositionList] 执行异常: {}", e);
            response.put("code",400);
            response.put("message","服务器错误");
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/deleteBoxDetail")
    public ResponseEntity<?> deleteBoxDetail(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/deleteBoxDetail] 请求参数: {}", accessories);
            accessoriesService.deleteBoxDetail(accessories);
            response.put("code", 200);
            response.put("message", "操作成功");
            logger.info("[/deleteBoxDetail] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch(Exception e){
            logger.error("[/deleteBoxDetail] 执行异常: {}", e);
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
            logger.info("[/pda/accessoriesShelving] 请求参数: {}", accessories);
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
            logger.info("[/pda/accessoriesShelving] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/accessoriesShelving] 执行异常: {}", e);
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
            logger.info("[/pda/accessoriesDelist] 请求参数: {}", accessories);
            boolean result = accessoriesService.accessoriesDelist(accessories);
            if(result){
                response.put("code", 200);
                response.put("message", "操作成功");
            logger.info("[/pda/accessoriesDelist] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }

        }catch (Exception e){
            logger.error("[/pda/accessoriesDelist] 执行异常: {}", e);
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
            logger.info("[/pda/fabricShelving] 请求参数: {}", fabric);
            boolean result = accessoriesService.fabricShelving(fabric);
            if(result){
                response.put("code", 200);
                response.put("message", "操作成功");
            logger.info("[/pda/fabricShelving] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }

        }catch (Exception e){
            logger.error("[/pda/fabricShelving] 执行异常: {}", e);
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
            logger.info("[/pda/fabricBoxShelving] 请求参数: {}", fabric);
            boolean result = accessoriesService.fabricBoxShelving(fabric);
            if(result){
                response.put("code", 200);
                response.put("message", "操作成功");
            logger.info("[/pda/fabricBoxShelving] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }

        }catch (Exception e){
            logger.error("[/pda/fabricBoxShelving] 执行异常: {}", e);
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
            logger.info("[/pda/fabricDelist] 请求参数: {}", fabric);
            boolean result = accessoriesService.fabricDelist(fabric);
            if(result){
                response.put("code", 200);
                response.put("message", "操作成功");
            logger.info("[/pda/fabricDelist] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }

        }catch (Exception e){
            logger.error("[/pda/fabricDelist] 执行异常: {}", e);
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
            logger.info("[/pda/fabricUpdate] 请求参数: {}", fabric);
            boolean result = accessoriesService.fabricUpdate(fabric);
            if(result){
                response.put("code", 200);
                response.put("message", "操作成功");
            logger.info("[/pda/fabricUpdate] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }

        }catch (Exception e){
            logger.error("[/pda/fabricUpdate] 执行异常: {}", e);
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
            logger.info("[/searchInventoryData] 请求参数: {}", accessories);
            Map<String,Object> list = accessoriesService.searchInventoryData(accessories);
            response.put("code", 200);
            response.put("data", list);
            logger.info("[/searchInventoryData] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            logger.error("[/searchInventoryData] 执行异常: {}", e);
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
            logger.info("[/addPickingList] 请求参数: {}", pickingListDTO);
            boolean result = accessoriesService.addPickingList(pickingListDTO);
            if(result){
                response.put("code", 200);
            logger.info("[/addPickingList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e) {
            logger.error("[/addPickingList] 执行异常: {}", e);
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
            logger.info("[/getPickingList] 请求参数: {}", accessories);
            Map<String,Object> result = accessoriesService.getPickingList(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getPickingList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e) {
            logger.error("[/getPickingList] 执行异常: {}", e);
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
            logger.info("[/getPickingDetail] 请求参数: {}", accessories);
            List<Accessories> result = accessoriesService.getPickingDetail(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getPickingDetail] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e) {
            logger.error("[/getPickingDetail] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", "服务器错误");
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/pda/pickOrder")
    public ResponseEntity<?> pickOrder(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/pda/pickOrder] 请求参数: {}", accessories);
            String result = accessoriesService.pickOrder(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/pda/pickOrder] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/pickOrder] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/deleteFlBase")
    public ResponseEntity<?> deleteFlBase(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/deleteFlBase] 请求参数: {}", accessories);
            boolean result = accessoriesService.deleteFlBase(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/deleteFlBase] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/deleteFlBase] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/updateFlBase")
    public ResponseEntity<?> updateFlBase(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/updateFlBase] 请求参数: {}", accessories);
            boolean result = accessoriesService.updateFlBase(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/updateFlBase] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/updateFlBase] 执行异常: {}", e);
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
            logger.info("[/getStorageOrderList] 请求参数: {}", accessories);
            Map<String,Object> result = accessoriesService.getStorageOrderList(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getStorageOrderList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getStorageOrderList] 执行异常: {}", e);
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
            logger.info("[/inStorageCodeComplete] 请求参数: {}", accessories);
            boolean result = accessoriesService.inStorageCodeComplete(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/inStorageCodeComplete] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/inStorageCodeComplete] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/getStorageOrderDetail")
    public ResponseEntity<?> getStorageOrderDetail(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/getStorageOrderDetail] 请求参数: {}", accessories);

            List<Accessories> result = accessoriesService.getStorageOrderDetail(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getStorageOrderDetail] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getStorageOrderDetail] 执行异常: {}", e);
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
            logger.info("[/completeToZT] 请求参数: {}", accessories);
            boolean result = accessoriesService.completeToZT(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/completeToZT] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/completeToZT] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/remind")
    public ResponseEntity<?> remind(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/remind] 请求参数: {}", accessories);
            String context = accessories.getInStorageCode() +" -- 此订单已完成上架,请对应人员在中台完成入库！";
            feiShuPushService.sendFlNoToZT(context);
            logger.info("[/remind] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/remind] 执行异常: {}", e);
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
            logger.info("[/addInStorageCode] 请求参数: {}", accessories);
            boolean result = accessoriesService.addInStorageCode(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/addInStorageCode] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/addInStorageCode] 执行异常: {}", e);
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
            logger.info("[/reportException] 请求参数: {}", accessories);
            boolean result = accessoriesService.reportException(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/reportException] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/reportException] 执行异常: {}", e);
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
            logger.info("[/selectExceptionList] 请求参数: {}", accessories);

            Map<String,Object>  result = accessoriesService.selectExceptionList(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/selectExceptionList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/selectExceptionList] 执行异常: {}", e);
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
            logger.info("[/updateException] 请求参数: {}", accessories);
            boolean result = accessoriesService.updateException(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/updateException] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/updateException] 执行异常: {}", e);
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
            logger.info("[/deleteException] 请求参数: {}", accessories);
            boolean result = accessoriesService.deleteException(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/deleteException] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/deleteException] 执行异常: {}", e);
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
            logger.info("[/addSourceOrder] 请求参数: {}", originOrder);
            boolean result = accessoriesService.addSourceOrder(originOrder);
            if(result){
                response.put("code", 200);
            logger.info("[/addSourceOrder] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/addSourceOrder] 执行异常: {}", e);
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
            logger.info("[/getSourceOrderList] 请求参数: {}", originOrder);

            Map<String,Object>  result = accessoriesService.getSourceOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getSourceOrderList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getSourceOrderList] 执行异常: {}", e);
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
            logger.info("[/getSourceOrderDetail] 请求参数: {}", originOrder);

            List<Accessories> result = accessoriesService.getSourceOrderDetail(originOrder);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getSourceOrderDetail] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getSourceOrderDetail] 执行异常: {}", e);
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
            logger.info("[/generateOutOrder] 请求参数: {}", originOrder);
            boolean result = accessoriesService.generateOutOrder(originOrder);
            if(result){
                response.put("code", 200);
            logger.info("[/generateOutOrder] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/generateOutOrder] 执行异常: {}", e);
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
            logger.info("[/getOutStorageOrderList] 请求参数: {}", originOrder);

            Map<String,Object>  result = accessoriesService.getOutStorageOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getOutStorageOrderList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getOutStorageOrderList] 执行异常: {}", e);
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
            logger.info("[/getOutStorageOrderDetail] 请求参数: {}", originOrder);
            List<Accessories> result = accessoriesService.getOutStorageOrderDetail(originOrder);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getOutStorageOrderDetail] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getOutStorageOrderDetail] 执行异常: {}", e);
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
            logger.info("[/validateStock] 请求参数: {}", accessoriesList);
            List<Accessories> result = accessoriesService.validateStock(accessoriesList);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/validateStock] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/validateStock] 执行异常: {}", e);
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
            logger.info("[/createPickingOrder] 请求参数: {}", accessoriesList);
            boolean result = accessoriesService.createPickingOrder(accessoriesList);
            if(result){
                response.put("code", 200);
            logger.info("[/createPickingOrder] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/createPickingOrder] 执行异常: {}", e);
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
            logger.info("[/getPickingOrderList] 请求参数: {}", originOrder);

            Map<String,Object>  result = accessoriesService.getPickingOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getPickingOrderList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getPickingOrderList] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/getPickingOrderDetail")
    public ResponseEntity<?> getPickingOrderDetailList(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/getPickingOrderDetail] 请求参数: {}", originOrder);

            List<Accessories>  result = accessoriesService.getPickingOrderDetailList(originOrder);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getPickingOrderDetail] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getPickingOrderDetail] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/assignPickingOrder")
    public ResponseEntity<?> assignPickingOrder(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/assignPickingOrder] 请求参数: {}", originOrder);
            boolean result = accessoriesService.assignPickingOrder(originOrder);
            if(result){
                response.put("code", 200);
            logger.info("[/assignPickingOrder] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/assignPickingOrder] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/pda/getPickingOrderByUserId")
    public ResponseEntity<?> getPickingOrderByUserId(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/pda/getPickingOrderByUserId] 请求参数: {}", originOrder);
            List<OriginOrder> result = accessoriesService.getPickingOrderByUserId(originOrder);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/pda/getPickingOrderByUserId] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/getPickingOrderByUserId] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/pda/submitPickingItem")
    public ResponseEntity<?> submitPickingItem(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/pda/submitPickingItem] 请求参数: {}", accessories);
            boolean result = accessoriesService.submitPickingItem(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/pda/submitPickingItem] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/submitPickingItem] 执行异常: {}", e);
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
            logger.info("[/pda/completePickingOrder] 请求参数: {}", accessories);
            boolean result = accessoriesService.completePickingOrder(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/pda/completePickingOrder] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/completePickingOrder] 执行异常: {}", e);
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
            logger.info("[/getCollectOrderList] 请求参数: {}", originOrder);
            Map<String,Object>  result = accessoriesService.getCollectOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getCollectOrderList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getCollectOrderList] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/pda/pickingBindStorage")
    public ResponseEntity<?> pickingBindStorage(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/pda/pickingBindStorage] 请求参数: {}", accessories);
            boolean result = accessoriesService.PickingbindStorage(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/pda/pickingBindStorage] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/pickingBindStorage] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/createShipOrder")
    public ResponseEntity<?> createShipOrder(@RequestBody List<Accessories> accessoriesList){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/createShipOrder] 请求参数: {}", accessoriesList);
            boolean result = accessoriesService.createShipOrder(accessoriesList);
            if(result){
                response.put("code", 200);
            logger.info("[/createShipOrder] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/createShipOrder] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/getDeliveryOrderList")
    public ResponseEntity<?> getDeliveryOrderList(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/getDeliveryOrderList] 请求参数: {}", originOrder);
            Map<String,Object>  result = accessoriesService.getDeliveryOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getDeliveryOrderList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getDeliveryOrderList] 执行异常: {}", e);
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
            logger.info("[/pda/getCollectOrderList] 请求参数: {}", originOrder);
            List<OriginOrder>  result = accessoriesService.pdaGetCollectOrderList(originOrder);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/pda/getCollectOrderList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/getCollectOrderList] 执行异常: {}", e);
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
            logger.info("[/pda/bindStorageForDelivery] 请求参数: {}", accessories);
            boolean result = accessoriesService.bindStorageForDelivery(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/pda/bindStorageForDelivery] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/bindStorageForDelivery] 执行异常: {}", e);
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
            logger.info("[/pda/verifyShipOrder] 请求参数: {}", originOrder);
            boolean result = accessoriesService.verifyShipOrder(originOrder);
            if(result){
                response.put("code", 200);
            logger.info("[/pda/verifyShipOrder] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/verifyShipOrder] 执行异常: {}", e);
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
            logger.info("[/pda/delivery] 请求参数: {}", originOrder);
            boolean result = accessoriesService.delivery(originOrder);
            if(result){
                response.put("code", 200);
            logger.info("[/pda/delivery] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/delivery] 执行异常: {}", e);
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
            logger.info("[/pda/submitShortage] 请求参数: {}", accessories);
            boolean result = accessoriesService.submitShortage(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/pda/submitShortage] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/pda/submitShortage] 执行异常: {}", e);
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
            logger.info("[/confirmLogisticsCode] 请求参数: {}", originOrder);
            boolean result = accessoriesService.confirmLogisticsCode(originOrder);
            if(result){
                response.put("code", 200);
            logger.info("[/confirmLogisticsCode] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/confirmLogisticsCode] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    //查询拣货状态
    @PostMapping("/getPickingStatus")
    public ResponseEntity<?> getPickingStatus(@RequestBody List<Accessories> accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/getPickingStatus] 请求参数: {}", accessories);
            List<Object>  result = accessoriesService.getPickingStatus(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getPickingStatus] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getPickingStatus] 执行异常: {}", e);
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
            logger.info("[/editSourceOrderItem] 请求参数: {}", accessories);
            boolean result = accessoriesService.editSourceOrderItem(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/editSourceOrderItem] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/editSourceOrderItem] 执行异常: {}", e);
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
            logger.info("[/addStorage] 请求参数: {}", storage);
            boolean result = accessoriesService.addStorage(storage);
            if(result){
                response.put("code", 200);
            logger.info("[/addStorage] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/addStorage] 执行异常: {}", e);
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
            logger.info("[/deleteSourceOrder] 请求参数: {}", originOrder);
            boolean result = accessoriesService.deleteSourceOrder(originOrder);
            if(result){
                response.put("code", 200);
            logger.info("[/deleteSourceOrder] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/deleteSourceOrder] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    //查询库存流水
    @PostMapping("/getInventoryFlow")
    public ResponseEntity<?> getInventoryFlow(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/getInventoryFlow] 请求参数: {}", accessories);
            Map<String,Object>  result = accessoriesService.getInventoryFlow(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getInventoryFlow] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getInventoryFlow] 执行异常: {}", e);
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
            logger.info("[/unfreezeInventory] 请求参数: {}", accessories);
            boolean result = accessoriesService.unfreezeInventory(accessories);
            if(result){
                response.put("code", 200);
            logger.info("[/unfreezeInventory] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/unfreezeInventory] 执行异常: {}", e);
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
            logger.info("[/voidPickingOrder] 请求参数: {}", originOrder);
            boolean result = accessoriesService.voidPickingOrder(originOrder);
            if(result){
                response.put("code", 200);
            logger.info("[/voidPickingOrder] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/voidPickingOrder] 执行异常: {}", e);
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
            logger.info("[/reassignPickingItemStorage] 请求参数: {}", items);
            boolean result = accessoriesService.reassignPickingItemStorage(items);
            if(result){
                response.put("code", 200);
            logger.info("[/reassignPickingItemStorage] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/reassignPickingItemStorage] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    //查询发货单明细
    @PostMapping("/getDeliveryOrderDetail")
    public ResponseEntity<?> getDeliveryOrderDetail(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/getDeliveryOrderDetail] 请求参数: {}", accessories);
            Map<String,Object>  result = accessoriesService.getDeliveryOrderDetail(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/getDeliveryOrderDetail] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getDeliveryOrderDetail] 执行异常: {}", e);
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
            logger.info("[/validateSourceOrder] 请求参数: {}", accessories);
            boolean  result = accessoriesService.validateSourceOrder(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/validateSourceOrder] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/validateSourceOrder] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    //编辑来源单详细
    @PostMapping("/editSourceOrderDetail")
    public ResponseEntity<?> editSourceOrderDetail(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/editSourceOrderDetail] 请求参数: {}", accessories);
            boolean  result = accessoriesService.editSourceOrderDetail(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
            logger.info("[/editSourceOrderDetail] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/editSourceOrderDetail] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/deleteOutbound")
    public ResponseEntity<?> deleteOutbound(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/deleteOutbound] 请求参数: {}", accessories);
            boolean  result = accessoriesService.deleteOutbound(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/deleteOutbound] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/deleteOutbound] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/partialComplete")
    public ResponseEntity<?> partialComplete(@RequestBody List<Accessories> accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/partialComplete] 请求参数: {}", accessories);
            boolean  result = accessoriesService.partialComplete(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/partialComplete] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/partialComplete] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/getStockTakeList")
    public ResponseEntity<?> getStockTakeList(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/getStockTakeList] 请求参数: {}", accessories);
            Map<String,Object>  result = accessoriesService.getStockTakeList(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/getStockTakeList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/getStockTakeList] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/assignStockTake")
    public ResponseEntity<?> assignStockTake(@RequestBody List<Accessories> accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/assignStockTake] 请求参数: {}", accessories);
            boolean  result = accessoriesService.assignStockTake(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/assignStockTake] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/assignStockTake] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/searchCheckByUserId")
    public ResponseEntity<?> searchCheckByUserId(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/searchCheckByUserId] 请求参数: {}", accessories);
            List<Accessories>  result = accessoriesService.searchCheckByUserId(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/searchCheckByUserId] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/searchCheckByUserId] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/submitCheck")
    public ResponseEntity<?> submitCheck(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/submitCheck] 请求参数: {}", accessories);
            boolean  result = accessoriesService.submitCheck(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/submitCheck] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            logger.error("[/submitCheck] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/completeCheckTask")
    public ResponseEntity<?> completeCheckTask(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/completeCheckTask] 请求参数: {}", accessories);
            boolean  result = accessoriesService.completeCheckTask(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/completeCheckTask] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            System.out.println(e.getMessage());
            logger.error("[/completeCheckTask] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/updateUserStatus")
    // 权限控制：用户禁用需要 system/fl 用户管理权限之一。
    @PreAuthorize("hasAnyAuthority('fl:user:disable','system:user:disable')")
    public ResponseEntity<?> updateUserStatus(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/updateUserStatus] 请求参数: {}", accessories);
            boolean result = accessoriesService.updateUserStatus(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/updateUserStatus] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            System.out.println(e.getMessage());
            logger.error("[/updateUserStatus] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }


}
