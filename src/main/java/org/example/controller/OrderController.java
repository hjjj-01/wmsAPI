package org.example.controller;


import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.model.Orders;
import org.example.model.Packing;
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
    /** 接口说明：新增库位订单；HTTP：POST /api/Orders/addOrders。 */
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

    /** 接口说明：查询订单；HTTP：POST /api/Orders/getOrders。 */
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
    /** 接口说明：查询上级订单；HTTP：POST /api/Orders/getSupOrders。 */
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
    /** 接口说明：退回库位订单；HTTP：POST /api/Orders/backOrders。 */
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
    /** 接口说明：退回上级订单；HTTP：POST /api/Orders/backSupOrders。 */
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
    /** 接口说明：查询订单；HTTP：POST /api/Orders/checkOrders。 */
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
    /** 接口说明：审核订单；HTTP：POST /api/Orders/checkingOrders。 */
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
    /** 接口说明：查询工作审核视图；HTTP：POST /api/Orders/checkworkView。 */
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
    /** 接口说明：完成订单；HTTP：POST /api/Orders/completeOrders。 */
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
    /** 接口说明：修改订单备注；HTTP：POST /api/Orders/changeRemark。 */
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
    /** 接口说明：查询二级订单；HTTP：POST /api/Orders/getOrdersSecond。 */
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
    /** 接口说明：查询全部二级订单；HTTP：POST /api/Orders/getOrdersSecondAll。 */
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
    /** 接口说明：设置多货位商品；HTTP：POST /api/Orders/setMulgoods。 */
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
    /** 接口说明：取消订单；HTTP：POST /api/Orders/cancelOrders。 */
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
    /** 接口说明：完成作业；HTTP：POST /api/Orders/completeWork。 */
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
    /** 接口说明：查询员工；HTTP：GET /api/Orders/getEmployee。 */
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
    /** 接口说明：查询SKU名称；HTTP：POST /api/Orders/getSkuName。 */
    @PostMapping("/getSkuName")
    public ResponseEntity<Map<String,Object>> getSkuName (@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            Orders orders1 = ordersService.getSkuName(orders);
            response.put("success",true);
            response.put("message","查询成功");
            response.put("data",orders1);
            return new ResponseEntity<>(response,HttpStatus.OK);

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    public static class FaceDTO{
        private String person;

        public String getPerson() {
            return person;
        }

        public void setPerson(String person) {
            this.person = person;
        }
    }
    /** 接口说明：提交人脸信息；HTTP：POST /api/Orders/commitFace。 */
    @PostMapping("/commitFace")
    public ResponseEntity<?> commitFace (@RequestBody FaceDTO faceDTO){
        Map<String,Object> response = new HashMap<>();
        try{
            String person = faceDTO.getPerson();
            boolean result = ordersService.commitFace(person);
            if(result){
                response.put("success",true);
                response.put("message","提交成功");
                return  new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","提交失败");
                return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
            }
        }catch (Exception e){
            e.printStackTrace();
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    /** 接口说明：新增重包信息；HTTP：POST /api/Orders/addRepackInfo。 */
    @PostMapping("/addRepackInfo")
    public ResponseEntity<?> addRepackInfo (@RequestBody Orders orders) {
        Map<String, Object> response = new HashMap<>();
        try {
            boolean result = ordersService.addRepackInfo(orders);
            if (result) {
                response.put("success", true);

                response.put("code", 200);
                return new ResponseEntity<>(response, HttpStatus.OK);
            } else {
                response.put("success", false);
                response.put("message", "提交失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：校验SKU；HTTP：POST /api/Orders/validateSku。 */
    @PostMapping("/validateSku")
    public ResponseEntity<?> validateSku (@RequestBody Packing packing){
        Map<String,Object> response = new HashMap<>();
        try {
            String result = ordersService.validateSku(packing);
            if (result != null) {
                response.put("success", true);
                response.put("code", 200);
                response.put("data", result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            } else {
                response.put("success", false);
                response.put("message", "提交失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：提交打包SKU；HTTP：POST /api/Orders/commitPackSku。 */
    @PostMapping("/commitPackSku")
    public ResponseEntity<?> commitPackSku (@RequestBody List<Packing> packingList){
        Map<String,Object> response = new HashMap<>();
        try {
            String result = ordersService.commitPackSku(packingList);
            if (result != null) {
                response.put("success", true);
                response.put("code", 200);
                response.put("data", result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            } else {
                response.put("success", false);
                response.put("message", "提交失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：查询PDA打包记录；HTTP：POST /api/Orders/pdaPackSkuRecord。 */
    @PostMapping("/pdaPackSkuRecord")
    public ResponseEntity<?> pdaPackSkuRecord (@RequestBody Packing packing){
        Map<String,Object> response = new HashMap<>();
        try {
            Map<String,Object> result = ordersService.pdaPackSkuRecord(packing);
            if (result != null) {
                response.put("success", true);
                response.put("code", 200);
                response.put("data", result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            } else {
                response.put("success", false);
                response.put("message", "提交失败");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

}
