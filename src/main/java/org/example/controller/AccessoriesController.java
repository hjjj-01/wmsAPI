package org.example.controller;

import org.example.DTO.AccessorySupplierMatchRequest;
import org.example.DTO.AccessorySupplierMatchResult;
import org.example.DTO.OutboundAccessoryWebhookItem;
import org.example.DTO.AccessoryBatchStandardWeightRequest;
import org.example.DTO.AccessoryBatchTransferRequest;
import org.example.DTO.PickingListDTO;
import org.example.model.*;
import org.example.service.AccessoriesService;
import org.example.service.FeiShuPushService;
import org.example.service.FlOutboundShortageService;
import org.example.service.LasenyunOmsBuildService;
import org.example.service.PermissionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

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
    private FlOutboundShortageService flOutboundShortageService;
    @Autowired
    private LasenyunOmsBuildService lasenyunOmsBuildService;
    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private PermissionService permissionService;

    /** 接口说明：按名称查询辅料；HTTP：POST /api/fl/print/searchName。 */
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

    /** 接口说明：查询辅料编码；HTTP：POST /api/fl/print/searchCode。 */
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
    /** 接口说明：根据辅料编码查询名称；HTTP：POST /api/fl/pda/codetoName。 */
    @PostMapping("/pda/codetoName")
    public ResponseEntity<?> codetoName(@RequestBody Accessories accessories,
                                        @RequestParam(defaultValue = "false") boolean activeOnly){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/pda/codetoName] 请求参数: {}", accessories);
            String flName = accessoriesService.codetoName(accessories, activeOnly);
            response.put("code",200);
            response.put("data",flName);
            logger.info("[/pda/codetoName] 执行成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e) {
            if (activeOnly && e instanceof IllegalArgumentException) {
                response.put("code", 400);
                response.put("message", e.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
            logger.error("[/pda/codetoName] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    /** PDA 查询启用辅料及当前标准重量；HTTP：POST /api/fl/pda/standardWeight/query。 */
    @PostMapping("/pda/standardWeight/query")
    public ResponseEntity<?> getAccessoryStandardWeight(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/pda/standardWeight/query] 请求参数: {}", accessories);
            response.put("code", 200);
            response.put("data", accessoriesService.getAccessoryStandardWeight(accessories));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/pda/standardWeight/query] 执行异常", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    /** PDA 计算并维护辅料标准重量；HTTP：POST /api/fl/pda/standardWeight/update。 */
    @PostMapping("/pda/standardWeight/update")
    public ResponseEntity<?> updateAccessoryStandardWeight(@RequestBody Accessories accessories, Authentication authentication){
        Map<String,Object> response = new HashMap<>();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) {
            response.put("code", 401);
            response.put("message", "请登录后再维护标准重量");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        try{
            accessories.setStandardUser(permissionService.findDisplayNameByUsername(authentication.getName()));
            logger.info("[/pda/standardWeight/update] 请求参数: {}", accessories);
            response.put("code", 200);
            response.put("data", accessoriesService.updateAccessoryStandardWeight(accessories));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/pda/standardWeight/update] 执行异常", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/pda/weightStocktake/query")
    public ResponseEntity<?> queryWeightStocktake(@RequestBody Accessories request){
        Map<String, Object> response = new HashMap<>();
        try {
            response.put("data", accessoriesService.queryWeightStocktake(request));
            response.put("code", 200);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("[/pda/weightStocktake/query] 执行异常", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/pda/weightStocktake/submit")
    public ResponseEntity<?> submitWeightStocktake(@RequestBody Accessories request){
        Map<String, Object> response = new HashMap<>();
        try {
            response.put("data", accessoriesService.submitWeightStocktake(request));
            response.put("code", 200);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("[/pda/weightStocktake/submit] 执行异常", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /** 接口说明：查询面料信息；HTTP：POST /api/fl/print/searchFabricInfo。 */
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
    /** 接口说明：提交装箱记录；HTTP：POST /api/fl/pda/commitBox。 */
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
    /** 接口说明：查询装箱记录；HTTP：POST /api/fl/print/searchBox。 */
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
    /** 接口说明：分页查询装箱数据；HTTP：POST /api/fl/searchBoxData。 */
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
    /** 接口说明：查询辅料明细；HTTP：POST /api/fl/selectFlDetailList。 */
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
    /** 接口说明：查询盘点任务辅料明细；HTTP：POST /api/fl/selectFlDetailListStockTask。 */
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

    /** 接口说明：查询面料基础档案；HTTP：POST /api/fl/selectFabricBaseList。 */
    @PostMapping("/selectFabricBaseList")
    public ResponseEntity<?> selectFabricBaseList(@RequestBody(required = false) Fabric fabric) {
        Map<String, Object> response = new HashMap<>();
        try {
            response.put("code", 200);
            response.put("data", accessoriesService.selectFabricBaseList(fabric));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("[/selectFabricBaseList] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", "服务器错误：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    /** 接口说明：新增辅料明细；HTTP：POST /api/fl/addFlDetail。 */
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

    /** 接口说明：注册用户；HTTP：POST /api/fl/Register。 */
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
    /** 接口说明：用户登录；HTTP：POST /api/fl/login。 */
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
    /** 接口说明：查询用户列表；HTTP：POST /api/fl/selectUserlList。 */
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
    /** 接口说明：查询装箱汇总；HTTP：POST /api/fl/checkBoxList。 */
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
    /** 接口说明：查询装箱明细；HTTP：POST /api/fl/checkBoxDetail。 */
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

    /** 接口说明：新增调波单；HTTP：POST /api/fl/tuningWave。 */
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
    /** 接口说明：查询调波单汇总；HTTP：POST /api/fl/tuningWaveList。 */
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
    /** 接口说明：查询调波单明细；HTTP：POST /api/fl/tuningWaveDetail。 */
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
    /** 接口说明：查询面料编码；HTTP：POST /api/fl/print/searchFabricCode。 */
    @PostMapping("/print/searchFabricCode")
    public ResponseEntity<?> searchFabricCode(@RequestBody Fabric fabric, Authentication authentication){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/print/searchFabricCode] 请求参数: {}", fabric);
            setFabricFlowOperator(fabric, authentication);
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
    /** 接口说明：查询库位列表；HTTP：POST /api/fl/selectPositionList。 */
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
    /** 接口说明：删除装箱明细；HTTP：POST /api/fl/deleteBoxDetail。 */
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
    /** 接口说明：辅料上架；HTTP：POST /api/fl/pda/accessoriesShelving。 */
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
    /** 接口说明：辅料下架；HTTP：POST /api/fl/pda/accessoriesDelist。 */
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
    /** 接口说明：面料上架；HTTP：POST /api/fl/pda/fabricShelving。 */
    @PostMapping("/pda/fabricShelving")
    public ResponseEntity<?> fabricShelving(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        String lockKey = "lock:fabricShelving:" + (fabric == null ? "null" : fabric.getFabricCode());
        try {
            logger.info("[/pda/fabricShelving] 请求参数: {}", fabric);
            Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 3, TimeUnit.SECONDS);
            if (locked == null || !locked) {
                response.put("code", 400);
                response.put("message", "操作过于频繁，请稍后重试");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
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
    /** 接口说明：面料装箱上架；HTTP：POST /api/fl/pda/fabricBoxShelving。 */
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
    @PostMapping("/batchFabricDelist")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> batchFabricDelist(@RequestBody List<Fabric> selections, Authentication authentication) {
        Map<String, Object> response = new HashMap<>();
        try {
            int count = accessoriesService.batchFabricDelist(selections,
                    permissionService.findDisplayNameByUsername(authentication.getName()));
            response.put("code", 200);
            response.put("message", "批量下架成功");
            response.put("data", count);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException e) {
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            logger.error("批量面料下架失败", e);
            response.put("code", 500);
            response.put("message", "批量下架失败，整批已回滚，请刷新重试");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/batchFabricTransfer")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> batchFabricTransfer(@RequestBody org.example.DTO.FabricBatchTransferRequest request,
                                                Authentication authentication) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (request == null) throw new IllegalArgumentException("请选择要移库的面料并填写目标跺脚架");
            int count = accessoriesService.batchFabricTransfer(request.selections, request.targetRackCode,
                    permissionService.findDisplayNameByUsername(authentication.getName()));
            response.put("code", 200);
            response.put("message", "批量移库成功");
            response.put("data", count);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException e) {
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            logger.error("批量面料移库失败", e);
            response.put("code", 500);
            response.put("message", "批量移库失败，整批已回滚，请刷新重试");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** 辅料批量移库：下架原库位并上架目标库位，整批在一个事务内完成。 */
    @PostMapping("/batchInventoryTransfer")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> batchInventoryTransfer(@RequestBody AccessoryBatchTransferRequest request,
                                                    Authentication authentication) {
        Map<String, Object> response = new HashMap<>();
        try {
            int count = accessoriesService.batchTransferInventory(request,
                    permissionService.findDisplayNameByUsername(authentication.getName()));
            response.put("code", 200);
            response.put("message", "批量移库成功");
            response.put("data", count);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException e) {
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            logger.error("批量辅料移库失败", e);
            response.put("code", 500);
            response.put("message", "批量移库失败，整批已回滚，请刷新重试");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // 已登录请求使用服务端姓名；兼容原有打印服务传入操作人的调用方式。
    private void setFabricFlowOperator(Fabric fabric, Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
            fabric.setCreateOperator(permissionService.findDisplayNameByUsername(authentication.getName()));
        }
    }

    /** 接口说明：面料下架；HTTP：POST /api/fl/pda/fabricDelist。 */
    @PostMapping("/pda/fabricDelist")
    public ResponseEntity<?> fabricDelist(@RequestBody Fabric fabric, Authentication authentication){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/pda/fabricDelist] 请求参数: {}", fabric);
            setFabricFlowOperator(fabric, authentication);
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
    /** 接口说明：更新面料信息；HTTP：POST /api/fl/pda/fabricUpdate。 */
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
    /** 接口说明：查询库存数据；HTTP：POST /api/fl/searchInventoryData。 */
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

    /** 接口说明：修改辅料库位库存备注；HTTP：POST /api/fl/updateStorageRemark。 */
    @PostMapping("/updateStorageRemark")
    public ResponseEntity<?> updateStorageRemark(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/updateStorageRemark] 请求参数: {}", accessories);
            boolean result = accessoriesService.updateStorageRemark(accessories);
            if(!result){
                response.put("code", 400);
                response.put("message", "该辅料在此库位没有有效库存记录");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            response.put("code", 200);
            response.put("message", "操作成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            logger.error("[/updateStorageRemark] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }


    //建立拣货单
    /** 接口说明：新增拣货单；HTTP：POST /api/fl/addPickingList。 */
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
    /** 接口说明：查询拣货单列表；HTTP：POST /api/fl/getPickingList。 */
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
    /** 接口说明：查询拣货单明细；HTTP：POST /api/fl/getPickingDetail。 */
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
    /** 接口说明：执行拣货；HTTP：POST /api/fl/pda/pickOrder。 */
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
    /** 接口说明：删除辅料基础信息；HTTP：POST /api/fl/deleteFlBase。 */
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
    /** 接口说明：修改辅料基础信息；HTTP：POST /api/fl/updateFlBase。 */
    @PostMapping("/updateFlBase")
    public ResponseEntity<?> updateFlBase(@RequestBody Accessories accessories, Authentication authentication){
        Map<String,Object> response = new HashMap<>();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) {
            response.put("code", 401);
            response.put("message", "请登录后再编辑辅料");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        try {
            accessories.setStandardUser(permissionService.findDisplayNameByUsername(authentication.getName()));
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
    /** 批量维护选中的辅料克重，盘点人为表单明确填写的人员。 */
    @PostMapping("/batchUpdateStandardWeight")
    public ResponseEntity<?> batchUpdateStandardWeight(@RequestBody AccessoryBatchStandardWeightRequest request,
                                                       Authentication authentication){
        Map<String, Object> response = new HashMap<>();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) {
            response.put("code", 401);
            response.put("message", "请登录后再批量维护标准重量");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        try {
            int count = accessoriesService.batchUpdateStandardWeight(request);
            logger.info("[/batchUpdateStandardWeight] 操作账号: {}, 盘点人: {}, 更新数量: {}",
                    authentication.getName(), request.getStandardUser(), count);
            response.put("code", 200);
            response.put("data", count);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("[/batchUpdateStandardWeight] 执行异常", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    //获取入库单信息
    /** 接口说明：查询入库单列表；HTTP：POST /api/fl/getStorageOrderList。 */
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
    /** 接口说明：完成入库编码；HTTP：POST /api/fl/inStorageCodeComplete。 */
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
    /** 接口说明：查询入库单明细；HTTP：POST /api/fl/getStorageOrderDetail。 */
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
    /** 接口说明：完成入库至中转；HTTP：POST /api/fl/completeToZT。 */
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
    /** 接口说明：发送入库提醒；HTTP：POST /api/fl/remind。 */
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
    /** 接口说明：新增入库编码；HTTP：POST /api/fl/addInStorageCode。 */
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
    /** 接口说明：上报异常；HTTP：POST /api/fl/reportException。 */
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
    /** 接口说明：查询异常列表；HTTP：POST /api/fl/selectExceptionList。 */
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
    /** 接口说明：更新异常；HTTP：POST /api/fl/updateException。 */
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
    /** 接口说明：删除异常；HTTP：POST /api/fl/deleteException。 */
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
    /** 接口说明：新增来源单；HTTP：POST /api/fl/addSourceOrder。 */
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
    /** 接口说明：查询来源单列表；HTTP：POST /api/fl/getSourceOrderList。 */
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
    /** 接口说明：查询来源单明细；HTTP：POST /api/fl/getSourceOrderDetail。 */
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

    /** 生产单环节按 OMS 供应状态重新核验辅料；已生成出库的辅料不会被覆盖。 */
    @PostMapping("/refreshSourceOrderInventory")
    public ResponseEntity<?> refreshSourceOrderInventory(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            if(originOrder == null || originOrder.getMainId() == null){
                throw new IllegalArgumentException("生产单ID不能为空");
            }
            response.put("code", 200);
            response.put("data", lasenyunOmsBuildService.refreshSourceOrderInventory(originOrder.getMainId()));
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e){
            logger.error("[/refreshSourceOrderInventory] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    //生成出库单
    /** 接口说明：生成出库单；HTTP：POST /api/fl/generateOutOrder。 */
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
    /** 接口说明：查询出库单列表；HTTP：POST /api/fl/getOutStorageOrderList。 */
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
    /** 接口说明：查询出库单明细；HTTP：POST /api/fl/getOutStorageOrderDetail。 */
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

    /** 接口说明：校验面料跺脚架/库位编码；HTTP：POST /api/fl/pda/checkStorageCode。 */
    @PostMapping("/pda/checkStorageCode")
    public ResponseEntity<?> checkStorageCode(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try{
            String storageCode = accessories == null ? null : accessories.getStorageCode();
            if(!accessoriesService.existsFabricStorageCode(storageCode)){
                response.put("code", 400);
                response.put("message", "跺脚架/库位编码不存在");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            response.put("code", 200);
            response.put("message", "校验通过");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch(Exception e){
            logger.error("[/pda/checkStorageCode] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    /** 接口说明：按面料名称查询同款面料在库位置；HTTP：POST /api/fl/pda/checkFabricNameStorage。 */
    @PostMapping("/pda/checkFabricNameStorage")
    public ResponseEntity<?> checkFabricNameStorage(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/pda/checkFabricNameStorage] 请求参数: {}", fabric);
            Fabric found = accessoriesService.findSameNameFabricStorage(fabric);
            response.put("code", 200);
            response.put("message", "查询成功");
            response.put("data", found);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch(Exception e){
            logger.error("[/pda/checkFabricNameStorage] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    /** 接口说明：面料盘点核验-扫跺脚架查在架面料明细；HTTP：POST /api/fl/pda/fabricStocktakeList。 */
    @PostMapping("/pda/fabricStocktakeList")
    public ResponseEntity<?> fabricStocktakeList(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/pda/fabricStocktakeList] 请求参数: {}", fabric);
            List<Fabric> list = accessoriesService.fabricStocktakeList(fabric);
            response.put("code", 200);
            response.put("message", "查询成功");
            response.put("data", list);
            response.put("total", list.size());
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch(Exception e){
            logger.error("[/pda/fabricStocktakeList] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/pda/fabricStocktakeEditList")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> fabricStocktakeEditList(@RequestBody Fabric fabric) {
        Map<String, Object> response = new HashMap<>();
        try {
            response.put("data", accessoriesService.fabricStocktakeEditList(fabric));
            response.put("code", 200);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            response.put("message", e.getMessage());
            response.put("code", 400);
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/pda/fabricStocktakeSave")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> fabricStocktakeSave(@RequestBody Fabric fabric, Authentication authentication) {
        Map<String, Object> response = new HashMap<>();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) {
            response.put("code", 401);
            response.put("message", "请登录后再进行面料盘点");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        try {
            fabric.setCreateOperator(permissionService.findDisplayNameByUsername(authentication.getName()));
            accessoriesService.saveFabricStocktake(fabric);
            response.put("code", 200);
            response.put("message", "盘点保存成功");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            response.put("message", e.getMessage());
            response.put("code", 400);
            return ResponseEntity.badRequest().body(response);
        }
    }

    /** 接口说明：面料盘点核验-查面料当前所在跺脚架（未上架返回 data=null）；HTTP：POST /api/fl/pda/fabricStocktakeVerify。 */
    @PostMapping("/pda/fabricStocktakeVerify")
    public ResponseEntity<?> fabricStocktakeVerify(@RequestBody Fabric fabric){
        Map<String,Object> response = new HashMap<>();
        try{
            logger.info("[/pda/fabricStocktakeVerify] 请求参数: {}", fabric);
            Fabric current = accessoriesService.findFabricCurrentBox(fabric);
            response.put("code", 200);
            response.put("message", "查询成功");
            response.put("data", current);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch(Exception e){
            logger.error("[/pda/fabricStocktakeVerify] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    /** 接口说明：设置或取消生产单加急；HTTP：POST /api/fl/updateSourceOrderUrgent。 */
    @PostMapping("/updateSourceOrderUrgent")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> updateSourceOrderUrgent(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.updateSourceOrderUrgent(originOrder);
            if(!result){
                response.put("code", 400);
                response.put("message", "生产单不存在或已禁用");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            response.put("code", 200);
            response.put("message", originOrder.getIsUrgent() == 1 ? "已设为加急" : "已取消加急");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (IllegalArgumentException e){
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }catch (Exception e){
            logger.error("[/updateSourceOrderUrgent] 执行异常", e);
            response.put("code", 500);
            response.put("message", "加急状态更新失败");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /** 接口说明：编辑生产单特殊情况；HTTP：POST /api/fl/updateSourceOrderSpecialSituation。 */
    @PostMapping("/updateSourceOrderSpecialSituation")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> updateSourceOrderSpecialSituation(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.updateSourceOrderSpecialSituation(originOrder);
            if(!result){
                response.put("code", 400);
                response.put("message", "生产单不存在或已禁用");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            response.put("code", 200);
            response.put("message", "特殊情况更新成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (IllegalArgumentException e){
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }catch (Exception e){
            logger.error("[/updateSourceOrderSpecialSituation] 执行异常", e);
            response.put("code", 500);
            response.put("message", "特殊情况更新失败");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /** 接口说明：编辑生产单的工厂与备注；HTTP：POST /api/fl/updateSourceOrderFactoryRemark。 */
    @PostMapping("/updateSourceOrderFactoryRemark")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> updateSourceOrderFactoryRemark(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = accessoriesService.updateSourceOrderFactoryRemark(originOrder);
            if(!result){
                response.put("code", 400);
                response.put("message", "生产单不存在或已禁用");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            response.put("code", 200);
            response.put("message", "工厂与备注更新成功");
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (IllegalArgumentException e){
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }catch (Exception e){
            logger.error("[/updateSourceOrderFactoryRemark] 执行异常", e);
            response.put("code", 500);
            response.put("message", "工厂与备注更新失败");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /** 接口说明：将出库单详情中勾选的辅料发送到Webhook；HTTP：POST /api/fl/sendOutboundAccessoriesWebhook。 */
    @PostMapping("/sendOutboundAccessoriesWebhook")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> sendOutboundAccessoriesWebhook(
            @RequestBody List<OutboundAccessoryWebhookItem> items){
        Map<String,Object> response = new HashMap<>();
        try {
            int itemCount = items == null ? 0 : items.size();
            logger.info("[/sendOutboundAccessoriesWebhook] 准备发送{}条辅料", itemCount);
            flOutboundShortageService.submit(items);
            response.put("code", 200);
            response.put("message", "缺料推送成功");
            response.put("data", itemCount);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (IllegalArgumentException e){
            logger.warn("[/sendOutboundAccessoriesWebhook] 请求参数无效: {}", e.getMessage());
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }catch (IllegalStateException e){
            logger.error("[/sendOutboundAccessoriesWebhook] 发送失败: {}", e.getMessage());
            response.put("code", 502);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_GATEWAY);
        }catch (Exception e){
            logger.error("[/sendOutboundAccessoriesWebhook] 执行异常", e);
            response.put("code", 500);
            response.put("message", "缺料推送失败");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    //验证库存
    /** 接口说明：校验库存；HTTP：POST /api/fl/validateStock。 */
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
    /** 接口说明：创建拣货单；HTTP：POST /api/fl/createPickingOrder。 */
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
    /** 接口说明：查询拣货订单列表；HTTP：POST /api/fl/getPickingOrderList。 */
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
    /** 接口说明：查询拣货订单明细；HTTP：POST /api/fl/getPickingOrderDetail。 */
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
    /** 接口说明：分配拣货单；HTTP：POST /api/fl/assignPickingOrder。 */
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
    /** 接口说明：按用户查询拣货单；HTTP：POST /api/fl/pda/getPickingOrderByUserId。 */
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
    /** 接口说明：提交拣货明细；HTTP：POST /api/fl/pda/submitPickingItem。 */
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
    /** 接口说明：完成拣货单；HTTP：POST /api/fl/pda/completePickingOrder。 */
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
    /** 接口说明：查询汇总单列表；HTTP：POST /api/fl/getCollectOrderList。 */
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
    /** 接口说明：拣货绑定库位；HTTP：POST /api/fl/pda/pickingBindStorage。 */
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
    /** 接口说明：创建发货单；HTTP：POST /api/fl/createShipOrder。 */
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
    /** 接口说明：查询发货单列表；HTTP：POST /api/fl/getDeliveryOrderList。 */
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
    /** 接口说明：PDA查询汇总单列表；HTTP：POST /api/fl/pda/getCollectOrderList。 */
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
    /** 接口说明：发货绑定库位；HTTP：POST /api/fl/pda/bindStorageForDelivery。 */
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
    /** 接口说明：校验发货单；HTTP：POST /api/fl/pda/verifyShipOrder。 */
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
    /** 接口说明：执行发货；HTTP：POST /api/fl/pda/delivery。 */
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
    /** 接口说明：提交缺货信息；HTTP：POST /api/fl/pda/submitShortage。 */
    @PostMapping("/pda/submitShortage")
    public ResponseEntity<?> submitShortage(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/pda/submitShortage] 请求参数: {}", accessories);
            response.put("data", accessoriesService.submitShortage(accessories));
            response.put("code", 200);
            logger.info("[/pda/submitShortage] 执行成功");
            return ResponseEntity.ok(response);
        }catch (Exception e){
            logger.error("[/pda/submitShortage] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @GetMapping("/pda/kitReturns/{pickingId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getKitReturns(@PathVariable Integer pickingId){
        Map<String,Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", accessoriesService.getPendingKitReturns(pickingId));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/pda/kitReturns/{pickingId}/confirm")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> confirmKitReturns(@PathVariable Integer pickingId, @RequestBody List<Long> returnIds,
                                               Authentication authentication){
        Map<String,Object> response = new HashMap<>();
        try {
            String operator = permissionService.findDisplayNameByUsername(authentication.getName());
            if(operator == null || operator.trim().isEmpty()) operator = authentication.getName();
            accessoriesService.confirmKitReturns(pickingId, returnIds, operator);
            response.put("code", 200);
            return ResponseEntity.ok(response);
        }catch(IllegalArgumentException | IllegalStateException e){
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }catch(Exception e){
            logger.error("四件套归还确认失败，拣货单ID={}", pickingId, e);
            response.put("code", 500);
            response.put("message", "归还确认失败，请重试");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    //提交发货单号
    /** 接口说明：确认物流单号；HTTP：POST /api/fl/confirmLogisticsCode。 */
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
    /** 接口说明：查询拣货状态；HTTP：POST /api/fl/getPickingStatus。 */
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
    /** 接口说明：编辑来源单明细；HTTP：POST /api/fl/editSourceOrderItem。 */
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
    @PostMapping("/batchAddStorage")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> batchAddStorage(@RequestBody List<Storage> rows, Authentication authentication) {
        Map<String, Object> response = new HashMap<>();
        try {
            int count = accessoriesService.batchAddStorage(rows,
                    permissionService.findDisplayNameByUsername(authentication.getName()));
            response.put("code", 200);
            response.put("data", count);
            response.put("message", "批量新增成功");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException e) {
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            logger.error("批量新增库位失败", e);
            response.put("code", 500);
            response.put("message", "批量新增失败，整批已回滚，请刷新核对后重试");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** 接口说明：新增库存库位；HTTP：POST /api/fl/addStorage。 */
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
    /** 接口说明：作废来源单；HTTP：POST /api/fl/deleteSourceOrder。 */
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
    /** 接口说明：查询库存流水；HTTP：POST /api/fl/getInventoryFlow。 */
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
    /** 接口说明：解冻库存；HTTP：POST /api/fl/unfreezeInventory。 */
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
    /** 接口说明：作废拣货单；HTTP：POST /api/fl/voidPickingOrder。 */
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
    /** 接口说明：重新分配拣货库位；HTTP：POST /api/fl/reassignPickingItemStorage。 */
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
    /** 接口说明：查询发货单明细；HTTP：POST /api/fl/getDeliveryOrderDetail。 */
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
    /** 接口说明：校验来源单辅料；HTTP：POST /api/fl/validateSourceOrder。 */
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

    /** 接口说明：查询来源单辅料供应商候选；HTTP：POST /api/fl/sourceOrderMatchCandidates。 */
    @PostMapping("/sourceOrderMatchCandidates")
    public ResponseEntity<?> sourceOrderMatchCandidates(@RequestBody AccessorySupplierMatchRequest request){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/sourceOrderMatchCandidates] 请求参数: {}", request);
            AccessorySupplierMatchResult result = accessoriesService.getSourceOrderMatchCandidates(request);
            response.put("code", 200);
            if(request.getAccessoriesList() != null && !request.getAccessoriesList().isEmpty()){
                response.put("data", accessoriesService.getSourceOrderMatchCandidates(request.getAccessoriesList()));
            }else{
                response.put("data", result);
            }
            logger.info("[/sourceOrderMatchCandidates] 执行成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("[/sourceOrderMatchCandidates] 执行异常: {}", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    //编辑来源单详细
    /** 接口说明：编辑来源单明细；HTTP：POST /api/fl/editSourceOrderDetail。 */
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

    /** 接口说明：作废出库记录；HTTP：POST /api/fl/deleteOutbound。 */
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

    /** 接口说明：部分完成业务单；HTTP：POST /api/fl/partialComplete。 */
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
    /** 接口说明：查询盘点任务列表；HTTP：POST /api/fl/getStockTakeList。 */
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

    /** 接口说明：查询辅料运营驾驶舱；HTTP：POST /api/fl/getOperationDashboard。 */
    @PostMapping("/getOperationDashboard")
    public ResponseEntity<?> getOperationDashboard(){
        Map<String,Object> response = new HashMap<>();
        try {
            Map<String,Object> result = accessoriesService.getOperationDashboard();
            response.put("code", 200);
            response.put("data", result);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/getOperationDashboard] 执行异常", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    /** 接口说明：文员在 OMS 完成库存发货后确认「已中台出库」；HTTP：POST /api/fl/confirmOmsOutbound。 */
    @PostMapping("/confirmOmsOutbound")
    @PreAuthorize("hasAnyAuthority('fl:accessories:goOffline')")
    public ResponseEntity<?> confirmOmsOutbound(@RequestBody OriginOrder originOrder,
                                                Authentication authentication){
        Map<String,Object> response = new HashMap<>();
        try {
            String operator = authentication == null ? "" : permissionService.findDisplayNameByUsername(authentication.getName());
            Map<String,Object> result = accessoriesService.confirmOmsOutbound(originOrder.getId(), operator);
            response.put("code", 200);
            response.put("message", "已确认中台出库");
            response.put("data", result);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (IllegalArgumentException | IllegalStateException e){
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }catch (Exception e){
            logger.error("[/confirmOmsOutbound] 执行异常", e);
            response.put("code", 500);
            response.put("message", "确认中台出库失败");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /** 接口说明：驾驶舱将生产单及关联单据标记为已发货；HTTP：POST /api/fl/markOperationOrderShipped。 */
    @PostMapping("/markOperationOrderShipped")
    @PreAuthorize("hasAnyAuthority('fl:accessories:goOffline')")
    public ResponseEntity<?> markOperationOrderShipped(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/markOperationOrderShipped] 生产单id: {}, 单号: {}", originOrder.getId(), originOrder.getSourceNo());
            Map<String,Object> result = accessoriesService.markOperationOrderShipped(originOrder.getId());
            response.put("code", 200);
            response.put("message", "已完成发货处理");
            response.put("data", result);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/markOperationOrderShipped] 执行异常", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    /** 接口说明：驾驶舱在全部有效拣货单完成后标记部分发货；不生成发货单。 */
    @PostMapping("/markOperationOrderPartiallyShipped")
    @PreAuthorize("hasAnyAuthority('fl:accessories:goOffline')")
    public ResponseEntity<?> markOperationOrderPartiallyShipped(@RequestBody OriginOrder originOrder){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/markOperationOrderPartiallyShipped] 生产单id: {}, 单号: {}",
                    originOrder.getId(), originOrder.getSourceNo());
            Map<String,Object> result = accessoriesService.markOperationOrderPartiallyShipped(originOrder.getId());
            response.put("code", 200);
            response.put("message", "已完成部分发货处理");
            response.put("data", result);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (Exception e){
            logger.error("[/markOperationOrderPartiallyShipped] 执行异常", e);
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/addStocktakeMaterial")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> addStocktakeMaterial(@RequestBody Accessories accessory, Authentication authentication) {
        Map<String, Object> response = new HashMap<>();
        try {
            String operator = permissionService.findDisplayNameByUsername(authentication.getName());
            accessoriesService.addStocktakeMaterial(accessory.getFlAllName(), operator);
            response.put("code", 200);
            response.put("message", "可盘点物料已新增");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            logger.error("新增可盘点物料失败", e);
            response.put("code", 500);
            response.put("message", "新增可盘点物料失败，请重试");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** 接口说明：分配盘点任务；HTTP：POST /api/fl/assignStockTake。 */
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

    /** 接口说明：按用户查询盘点任务；HTTP：POST /api/fl/searchCheckByUserId。 */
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
    @PostMapping("/cancelStockTakeAssignment")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> cancelStockTakeAssignment(@RequestBody List<Integer> ids) {
        Map<String, Object> response = new HashMap<>();
        try {
            response.put("data", accessoriesService.cancelStockTakeAssignment(ids));
            response.put("code", 200);
            response.put("message", "取消派单成功");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException e) {
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            logger.error("取消辅料盘点派单失败", e);
            response.put("code", 500);
            response.put("message", "取消派单失败，整批已回滚，请刷新核对");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** 接口说明：提交盘点结果；HTTP：POST /api/fl/submitCheck。 */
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
    /** 接口说明：完成盘点任务；HTTP：POST /api/fl/completeCheckTask。 */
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

    /** 接口说明：更新用户状态；HTTP：POST /api/fl/updateUserStatus。 */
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
    /** 接口说明：辅料下线；HTTP：POST /api/fl/goOffline。 */
    @PostMapping("/goOffline")
    @PreAuthorize("hasAnyAuthority('fl:accessories:goOffline')")
    public ResponseEntity<?> goOffline(@RequestBody List<Accessories> accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/goOffline] 请求参数: {}", accessories);
            boolean result = accessoriesService.goOffline(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/goOffline] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            System.out.println(e.getMessage());
            logger.error("[/goOffline] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

//    库位盘点后台查询
    @PostMapping("/getStockTakePositionList")
    public ResponseEntity<?> getStockTakePositionList(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/getStockTakePositionList] 请求参数: {}", accessories);
            Map<String,Object> result = accessoriesService.getStockTakePositionList(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/getStockTakePositionList] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            System.out.println(e.getMessage());
            logger.error("[/getStockTakePositionList] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

//    库位盘点派单
    @PostMapping("/cancelStockTakePositionAssignment")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> cancelStockTakePositionAssignment(@RequestBody List<Integer> ids) {
        Map<String, Object> response = new HashMap<>();
        try {
            response.put("data", accessoriesService.cancelStockTakePositionAssignment(ids));
            response.put("code", 200);
            response.put("message", "取消派单成功");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException e) {
            response.put("code", 400);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            logger.error("取消库位盘点派单失败", e);
            response.put("code", 500);
            response.put("message", "取消派单失败，整批已回滚，请刷新核对");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/assignStockTakePosition")
    public ResponseEntity<?> assignStockTakePosition(@RequestBody List<Accessories> accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/assignStockTakePosition] 请求参数: {}", accessories);
            boolean result = accessoriesService.assignStockTakePosition(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/assignStockTakePosition] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            System.out.println(e.getMessage());
            logger.error("[/assignStockTakePosition] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
//    PDA查询盘点
    @PostMapping("/searchStocktakePosition")
    public ResponseEntity<?> searchStocktakePosition(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/searchStocktakePosition] 请求参数: {}", accessories);
            List<Accessories> result = accessoriesService.searchStocktakePosition(accessories);
            if(result != null){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/searchStocktakePosition] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            System.out.println(e.getMessage());
            logger.error("[/searchStocktakePosition] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/stocktakePosition/activeAccessories")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> findStocktakePositionAccessories(@RequestBody List<String> codes) {
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", accessoriesService.findStocktakePositionAccessories(codes));
        return ResponseEntity.ok(response);
    }

//    PDA盘点提交 - 库位
    @PostMapping("/submitStocktakePosition")
    public ResponseEntity<?> submitStocktakePosition(@RequestBody List<Accessories> accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/submitStocktakePosition] 请求参数: {}", accessories);
            boolean result = accessoriesService.submitStocktakePosition(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/submitStocktakePosition] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            System.out.println(e.getMessage());
            logger.error("[/submitStocktakePosition] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/batchDeleteStockTakePosition")
    @PreAuthorize("hasAnyAuthority('fl:accessories:deleteStockTakePosition')")
    public ResponseEntity<?> batchDeleteStockTakePosition(@RequestBody List<Accessories> accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/batchDeleteStockTakePosition] 请求参数: {}", accessories);
            boolean result = accessoriesService.batchDeleteStockTakePosition(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/batchDeleteStockTakePosition] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            System.out.println(e.getMessage());
            logger.error("[/batchDeleteStockTakePosition] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/syncAccessoryToOutbound")
    public ResponseEntity<?> syncAccessoryToOutbound(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/syncAccessoryToOutbound] 请求参数: {}", accessories);
            boolean result = accessoriesService.syncAccessoryToOutbound(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/syncAccessoryToOutbound] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            System.out.println(e.getMessage());
            logger.error("[/syncAccessoryToOutbound] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/deleteOutboundItem")
    public ResponseEntity<?> deleteOutboundItem(@RequestBody Accessories accessories){
        Map<String,Object> response = new HashMap<>();
        try {
            logger.info("[/deleteOutboundItem] 请求参数: {}", accessories);
            boolean result = accessoriesService.deleteOutboundItem(accessories);
            if(result){
                response.put("code", 200);
                response.put("data", result);
                logger.info("[/deleteOutboundItem] 执行成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else{
                response.put("code", 400);
                response.put("message", "操作失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            System.out.println(e.getMessage());
            logger.error("[/deleteOutboundItem] 执行异常: {}", e);
            response.put("code",400);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
}
