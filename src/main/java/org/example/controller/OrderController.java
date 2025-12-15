package org.example.controller;


import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.model.Orders;
import org.example.service.ordersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
@CrossOrigin(
    origins = "*",
    methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.OPTIONS},
    allowedHeaders = "*",
    allowCredentials = "false",
    maxAge = 3600
)
@RestController
@RequestMapping("/api/Orders")
public class OrderController {
    @Autowired
    private ordersService ordersService;
    @PostMapping("/addOrders") //添加库位订单
    public ResponseEntity<Map<String,Object>> addOrders(@RequestBody List<Orders> orderlist){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orderlist == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            
            // 处理前端传入的字符串时间转换为LocalDateTime
            for(Orders order:orderlist) {
                if (order == null || order.getOrderNo() == null || order.getOrderNo().trim().isEmpty()) {
                    response.put("success", false);
                    response.put("message", "数据传输错误：订单号为空");
                    return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
                }
            }
//            System.out.println("数据没问题");
            int result = ordersService.addOrders(orderlist);
            if(result > 0){
                response.put("success",true);
                response.put("message","入库成功,插入"+result+"条记录");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","入库失败,插入"+result+"条记录");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch(Exception e){
            e.printStackTrace();
            response.put("success",false);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/getOrders")
    public ResponseEntity<Map<String,Object>> getOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
//        System.out.println("开始");
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                boolean result = ordersService.getOrders(orders);
                if(result){
                    response.put("success",true);
                    response.put("message","取单成功");
                    return new ResponseEntity<>(response,HttpStatus.OK);
                }else{
                    response.put("success",false);
                    response.put("message","取单失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }

            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/getSupOrders")
    public ResponseEntity<Map<String,Object>> getSupOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
//        System.out.println("开始");
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                boolean result = ordersService.getSupOrders(orders);
                if(result){
                    response.put("success",true);
                    response.put("message","取单成功");
                    return new ResponseEntity<>(response,HttpStatus.OK);
                }else{
                    response.put("success",false);
                    response.put("message","取单失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }

            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/backOrders")
    public ResponseEntity<Map<String,Object>> backOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
//        System.out.println("开始");
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                Orders result = ordersService.backOrders(orders);
                if(result != null){
                    response.put("success",true);
                    response.put("message","回单成功");
                    response.put("data",result);
                    return new ResponseEntity<>(response,HttpStatus.OK);
                }else{
                    response.put("success",false);
                    response.put("message","回单失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }

            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/backSupOrders")
    public ResponseEntity<Map<String,Object>> backSupOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
//        System.out.println("开始");
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                Orders result = ordersService.backSupOrders(orders);
                if(result != null){
                    response.put("success",true);
                    response.put("message","回单成功");
                    response.put("data",result);
                    return new ResponseEntity<>(response,HttpStatus.OK);
                }else{
                    response.put("success",false);
                    response.put("message","回单失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }

            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/checkOrders")
    public ResponseEntity<Map<String,Object>> checkOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                List<Orders> orderlist = ordersService.checkOrders(orders);
                if(orderlist != null){
                    response.put("success",true);
                    response.put("message","查询成功");
                    response.put("data",orderlist);
                    return new ResponseEntity<>(response,HttpStatus.OK);

                }else{
                    response.put("success",false);
                    response.put("message","查询失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }

            }
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/checkingOrders")
    public ResponseEntity<Map<String,Object>> checkingOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                List<Orders> orderlist = ordersService.checkingOrders(orders);
                if(orderlist != null){
                    response.put("success",true);
                    response.put("message","查询成功");
                    response.put("data",orderlist);
                    return new ResponseEntity<>(response,HttpStatus.OK);

                }else{
                    response.put("success",false);
                    response.put("message","查询失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }

            }
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/checkworkView")
    public ResponseEntity<Map<String,Object>> checkworkView(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                List<Orders> orderlist = ordersService.checkworkView(orders);
                if(orderlist != null){
                    response.put("success",true);
                    response.put("message","查询成功");
                    response.put("data",orderlist);
                    return new ResponseEntity<>(response,HttpStatus.OK);

                }else{
                    response.put("success",false);
                    response.put("message","查询失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }

            }
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/completeOrders")
    public ResponseEntity<Map<String,Object>> completeOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                boolean result = ordersService.completeOrders(orders);
                if(result){
                    response.put("success",true);
                    response.put("message","查询成功");
                    return new ResponseEntity<>(response,HttpStatus.OK);

                }else{
                    response.put("success",false);
                    response.put("message","查询失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }

            }
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/changeRemark")
    public ResponseEntity<Map<String,Object>> changeRemark(@RequestBody List<Orders> ordersList){
        Map<String,Object> response = new HashMap<>();
        for(Orders orders : ordersList){
            if(orders==null || orders.getRemark()==null || orders.getRemark().trim().isEmpty() ||
                    orders.getLogsId()==null){
                    throw new RuntimeException("数据传输错误");
                }
        }
        try{
            String result = ordersService.changeRemark(ordersList);
            if(result != null){
                response.put("success",true);
                response.put("message","修改成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","修改失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    //取单2
    @PostMapping("/getOrdersSecond")
    public ResponseEntity<Map<String,Object>> getOrdersSecond(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
//        System.out.println("开始");
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                boolean result = ordersService.getOrdersSecond(orders);
                if(result){
                    response.put("success",true);
                    response.put("message","取单成功");
                    return new ResponseEntity<>(response,HttpStatus.OK);
                }else{
                    response.put("success",false);
                    response.put("message","取单失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }

            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/getOrdersSecondAll")
    public ResponseEntity<Map<String,Object>> getOrdersSecondAll(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
//        System.out.println("开始");
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                boolean result = ordersService.getOrdersSecondAll(orders);
                if(result){
                    response.put("success",true);
                    response.put("message","取单成功");
                    return new ResponseEntity<>(response,HttpStatus.OK);
                }else{
                    response.put("success",false);
                    response.put("message","取单失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }

            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/setMulgoods")
    public ResponseEntity<Map<String,Object>> setMulgoods(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                boolean result = ordersService.setMulgoods(orders);
                if(result){
                    response.put("success",true);
                    response.put("message","提交成功");
                    return new ResponseEntity<>(response,HttpStatus.OK);
                }else{
                    response.put("success",false);
                    response.put("message","提交失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }

            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/cancelOrders")
    public ResponseEntity<Map<String,Object>> cancelOrders(@RequestBody List<Orders> orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else{
                boolean result = ordersService.cancelOrders(orders);
                if(result){
                    response.put("success",true);
                    response.put("message","取消成功");
                    return new ResponseEntity<>(response,HttpStatus.OK);
                }else{
                    response.put("success",false);
                    response.put("message","取消失败");
                    return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
                }
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/completeWork")
    public ResponseEntity<Map<String,Object>> completeWork(@RequestBody List<Orders> orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }else {
                boolean result = ordersService.completeWork(orders);
                if (result) {
                    response.put("success", true);
                    response.put("message", "完成成功");
                    return new ResponseEntity<>(response, HttpStatus.OK);
                } else {
                    response.put("success", false);
                    response.put("message", "完成失败");
                    return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
                }
            }
        }catch(Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);

        }

    }
    @GetMapping("/getEmployee")
    public ResponseEntity<Map<String,Object>> getEmployee(){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Orders> employeeList = ordersService.getEmployee();
            response.put("success",true);
            response.put("message","查询成功");
            response.put("data",employeeList);
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
        return new ResponseEntity<>(response,HttpStatus.OK);
    }


//    //查询所有库位订单，详细信息
//    @PostMapping("/checkStorageAll")
//    public ResponseEntity<Map<String,Object>> checkStorageAll(@RequestBody Storage storage){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            List<Storage> storageList = storageService.checkStorageAll(storage);
//            response.put("success",true);
//            response.put("message","查询成功");
//            response.put("data",storageList);
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//        return new ResponseEntity<>(response,HttpStatus.OK);
//    }





//    //修改备注
//    public static class markRequest {
//        private List<Storage> storagelist;
//        private String remark;
//
//        public List<Storage> getStoragelist() { return storagelist; }
//        public void setStoragelist(java.util.List<Storage> storagelist) { this.storagelist = storagelist; }
//        public String getRemark() { return remark; }
//        public void setRemark(String remark) { this.remark = remark; }
//    }
//    @PostMapping("/changeRemark")
//    public ResponseEntity<Map<String,Object>> changeRemark(@RequestBody markRequest request){
//        Map<String,Object> response = new HashMap<>();
//
//        try{
//            List<Storage> storagelist = request.getStoragelist();
//            String remark = request.getRemark();
//            if(storagelist == null || storagelist.isEmpty()){
//                response.put("success",false);
//                response.put("message","未指定派单的订单");
//            }
//            if(remark == null || remark.trim().isEmpty()){
//                response.put("success",false);
//                response.put("message","未设置派单人员");
//            }
//            for(Storage storage : storagelist){
//                if(storage.getOrders() == null || storage.getOrders().trim().isEmpty()){
//                    response.put("success",false);
//                    response.put("message","订单号异常");
//                    return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//                }
//
//            }
//            boolean result = storageService.changeRemark(storagelist,remark);
//            if(result){
//                response.put("success",true);
//                response.put("message","备注修改成功");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","备注修改失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    //修改订单结构体
//    public static class changeOrderRequest {
//        @JsonProperty("logs_id")  // 确保字段映射
//        private int logs_id;
//
//        @JsonProperty("changeorders")  // 确保字段映射
//        private String changeorders;
//
//        public int getLogId() { return logs_id; }
//        public void setLogId(int logs_id) { this.logs_id = logs_id; }
//        public String getChangeorders() { return changeorders; }
//        public void setChangeorders(String changeorders) { this.changeorders = changeorders; }
//    }
//    //修改订单
//    @PostMapping("/changeOrders")
//    public ResponseEntity<Map<String, Object>> changeOrders(@RequestBody changeOrderRequest request) {
//        Map<String, Object> response = new HashMap<>();
//        try {
//            Integer logs_id = request.getLogId();
//            String changeorders = request.getChangeorders();
//            // 打印日志查看接收到的参数
////            System.out.println("Received logs_id: " + logs_id);
////            System.out.println("Received changeorders: " + changeorders);
//
//            // 验证参数
//            if (logs_id == null || logs_id <= 0 || changeorders == null || changeorders.trim().isEmpty()) {
//                response.put("success", false);
//                response.put("message", "参数错误");
//                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
//            }
//
//            boolean result = storageService.changeOrders(logs_id, changeorders);
//            if (result) {
//                response.put("success", true);
//                response.put("message", "修改成功");
//                return new ResponseEntity<>(response, HttpStatus.OK);
//            } else {
//                response.put("success", false);
//                response.put("message", "修改失败");
//                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        } catch (Exception e) {
//            // 打印详细的异常信息到日志中
//            e.printStackTrace();
//            response.put("success", false);
//            response.put("message", e.getMessage());
//            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
//        }
//    }

//
//    @PostMapping("/changeCheck") //移库库位查询
//    public ResponseEntity<Map<String,Object>> checkOrder(@RequestBody Storage storage){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            if(storage.getOrders() == null || storage.getOrders().trim().isEmpty() ||
//                storage.getStorage1() == null || storage.getStorage1().trim().isEmpty() ||
//                storage.getNumber1() == null || storage.getNumber1().trim().isEmpty() ){
//                response.put("success",false);
//                response.put("message","信息未填写完全");
//                return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//            }
//            List<Storage> storageList = storageService.checkStorage(storage);
//            if(storageList != null && storageList.size() > 0){
//                response.put("success",true);
//                response.put("message","查询成功");
//                response.put("data",storageList);
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","订单不存在");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//
//    }

//移库
//    @PostMapping("/changeCommit")
//    public ResponseEntity<Map<String,Object>> moveStorage(@RequestBody Storage storage){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            if(storage.getOrders() == null || storage.getOrders().trim().isEmpty() ||
//               storage.getStorage1() == null || storage.getStorage1().trim().isEmpty() ||
//               storage.getTransit() == null || storage.getTransit().trim().isEmpty() ||
//               storage.getNumber1() == null || storage.getNumber1().trim().isEmpty()  ){
//                    response.put("success",false);
//                    response.put("message","信息未填写完全");
//                    return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//            }
//            boolean result = storageService.moveStorage(storage);
//            if(result){
//                response.put("success",true);
//                response.put("message","移库成功");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","移库失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }

//    //订单加急
//    @PostMapping("/setUrgent")
//    public ResponseEntity<Map<String,Object>> setUrgent(@RequestBody List<Storage> storagelist){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            if(storagelist == null || storagelist.size() == 0){
//                response.put("success",false);
//                response.put("message","信息未填写完全");
//                return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//            }
//            boolean result = storageService.setUrgent(storagelist);
//            if(result){
//                response.put("success",true);
//                response.put("message","加急成功");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else {
//                response.put("success", false);
//                response.put("message", "加急失败");
//                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }



//    //改变订单规模结构体
//    public static class SizeRequest {
//        private java.util.List<Storage> storagelist;
//        private String size;
//
//        public java.util.List<Storage> getStoragelist() { return storagelist; }
//        public void setStoragelist(java.util.List<Storage> storagelist) { this.storagelist = storagelist; }
//        public String getSizes() { return size; }
//        public void setSize(String size) { this.size = size; }
//    }
//    //改变订单规模
//    @PostMapping("/setSize")
//    public ResponseEntity<Map<String,Object>> setSize(@RequestBody SizeRequest request){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            List<Storage> storagelist = request.getStoragelist();
//            String size = request.getSizes();
//            if(storagelist == null || storagelist.isEmpty()){
//                response.put("success",false);
//                response.put("message","未指定派单的订单");
//                return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//            }
//            if(size == null || size.trim().isEmpty()){
//                response.put("success",false);
//                response.put("message","规模大小错误");
//                return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//            }
//            for(Storage storage : storagelist){
//                if(storage.getOrders() == null || storage.getOrders().trim().isEmpty()){
//                    response.put("success",false);
//                    response.put("message","订单号异常");
//                    return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//                }
//
//            }
//
//            boolean result = storageService.setSize(storagelist,size);
//            if(result){
//                response.put("success",true);
//                response.put("message","派单成功");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","派单失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }



//    //拣货完成
//    @PostMapping("/jhComplete") //压包完成
//    public ResponseEntity<Map<String,Object>> jhComplete(@RequestBody List<Storage> storagelist){
//        Map<String,Object> response = new HashMap<>();
//        try {
//            if (storagelist == null || storagelist.isEmpty()) {
//                response.put("success", false);
//                response.put("message", "未指定订单");
//            }
//            boolean result = storageService.jhComplete(storagelist);
//            if(result){
//                response.put("success",true);
//                response.put("message","拣货完成");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","订单错误");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("mseeage",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    //质检派单接收数据类
//    public static class DispatchRequest {
//        private java.util.List<Storage> storagelist;
//        private String dispatcher;
//
//        public java.util.List<Storage> getStoragelist() { return storagelist; }
//        public void setStoragelist(java.util.List<Storage> storagelist) { this.storagelist = storagelist; }
//        public String getDispatcher() { return dispatcher; }
//        public void setDispatcher(String dispatcher) { this.dispatcher = dispatcher; }
//    }
//    @PostMapping("/toQc") //质检派单
//    public ResponseEntity<Map<String,Object>> toQc(@RequestBody DispatchRequest request){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            List<Storage> storagelist = request.getStoragelist();
//            String dispatcher = request.getDispatcher();
//            if(storagelist == null || storagelist.isEmpty()){
//                response.put("success",false);
//                response.put("message","未指定派单的订单");
//            }
//            if(dispatcher == null || dispatcher.trim().isEmpty()){
//                response.put("success",false);
//                response.put("message","未指定派单对象");
//            }
//            for(Storage storage : storagelist){
//                if(storage.getOrders() == null || storage.getOrders().trim().isEmpty()){
//                    response.put("success",false);
//                    response.put("message","订单号异常");
//                    return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//                }else if(storage.getStatus().equals("拣货未完成")){
//                    response.put("success",false);
//                    response.put("message","拣货还未结束,不能进行派单");
//                    return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//                }
//
//            }
//
//            boolean result = storageService.toQc(storagelist,dispatcher);
//            if(result){
//                response.put("success",true);
//                response.put("message","派单成功");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","派单失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    @PostMapping("/qcComplete")//质检完成
//    public ResponseEntity<Map<String,Object>> qcComplete(@RequestBody List<Storage> storagelist){
//        Map<String,Object> response = new HashMap<>();
//        try {
//            if (storagelist == null || storagelist.isEmpty()) {
//                response.put("success", false);
//                response.put("message", "未指定订单");
//            }
//            boolean result = storageService.qcComplete(storagelist);
//            if(result){
//                response.put("success",true);
//                response.put("message","质检成功");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//
//                response.put("success",false);
//                response.put("message","失败，是否未质检派单");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            e.printStackTrace();
//            response.put("success",false);
//            response.put("mseeage",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    @PostMapping("/toZip") //压包派单
//    public ResponseEntity<Map<String,Object>> toZip(@RequestBody List<Storage> storagelist){
//        System.out.println(1);
//        Map<String,Object> response = new HashMap<>();
//        try {
//            if (storagelist == null || storagelist.isEmpty()) {
//                response.put("success", false);
//                response.put("message", "未指定订单");
//            }
//            System.out.println(3);
//
//            for(Storage storage : storagelist){
//                if(storage.getOrders() == null || storage.getOrders().trim().isEmpty()){
//                    response.put("success",false);
//                    response.put("message","订单号异常");
//                    return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//                }
//            }
//            System.out.println(2);
//
//            boolean result = storageService.toZip(storagelist);
//            if(result){
//                response.put("success",true);
//                response.put("message","压包派单成功");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","派单失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("mseeage",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    @PostMapping("/zipComplete") //压包完成
//    public ResponseEntity<Map<String,Object>> zipComplete(@RequestBody List<Storage> storagelist){
//        Map<String,Object> response = new HashMap<>();
//        try {
//            if (storagelist == null || storagelist.isEmpty()) {
//                response.put("success", false);
//                response.put("message", "未指定订单");
//            }
//            boolean result = storageService.zipComplete(storagelist);
//            if(result){
//                response.put("success",true);
//                response.put("message","压包完成");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","订单错误");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("mseeage",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    @PostMapping("/toPackage") //打包派单
//    public ResponseEntity<Map<String,Object>> toPackage(@RequestBody List<Storage> storagelist){
//        Map<String,Object> response = new HashMap<>();
//        try {
//            if (storagelist == null || storagelist.isEmpty()) {
//                response.put("success", false);
//                response.put("message", "未指定订单");
//            }
//            boolean result = storageService.toPackage(storagelist);
//            if(result){
//                response.put("success",true);
//                response.put("message","打包派单完成");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","提交失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("mseeage",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    @PostMapping("/packComplete") //打包完成
//    public ResponseEntity<Map<String,Object>> packComplete(@RequestBody List<Storage> storagelist){
//        Map<String,Object> response = new HashMap<>();
//        try {
//            if (storagelist == null || storagelist.isEmpty()) {
//                response.put("success", false);
//                response.put("message", "未指定订单");
//            }
//            boolean result = storageService.packComplete(storagelist);
//            if(result){
//                response.put("success",true);
//                response.put("message","打包完成");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","提交失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("mseeage",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    @PostMapping("/outstock") //发货
//    public ResponseEntity<Map<String,Object>> outstock(@RequestBody List<Storage> storagelist){
//        Map<String,Object> response = new HashMap<>();
//        try {
//            if (storagelist == null || storagelist.isEmpty()) {
//                response.put("success", false);
//                response.put("message", "未指定订单");
//            }
//            boolean result = storageService.outstock(storagelist);
//            if(result){
//                response.put("success",true);
//                response.put("message","发货完成");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","提交失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("mseeage",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }

}
