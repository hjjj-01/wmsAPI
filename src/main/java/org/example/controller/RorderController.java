package org.example.controller;


import org.example.model.Orders;
import org.example.service.CordersService;
import org.example.service.RordersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
@RequestMapping("/api/repair")
public class RorderController {
    @Autowired
    private RordersService rordersService;
    //添加订单
    @PostMapping("/setOrders")
    public ResponseEntity<Map<String,Object>> addOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            
            boolean result = rordersService.addOrders(orders);
            if(result){
                response.put("success",true);
                response.put("message","登记成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","登记失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch(Exception e){
            e.printStackTrace();
            response.put("success",false);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
   //查询订单
    @PostMapping("/checkLogs")
    public ResponseEntity<Map<String,Object>> checkOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
                List<Orders> orderlist = rordersService.checkLogs(orders);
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

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    //查询缺货记录
//    @GetMapping("/getLackGoods")
//    public ResponseEntity<Map<String,Object>> getLackGoods(){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            List<Orders> orderlist = cordersService.getLackGoods();
//            if(orderlist != null){
//                response.put("success",true);
//                response.put("message","查询成功");
//                response.put("data",orderlist);
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","查询失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//
//    }
//    //查询已完成订单
//    @PostMapping("/checkCordersComplete")
//    public ResponseEntity<Map<String,Object>> checkCordersComplete(@RequestBody Orders orders){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            if(orders == null){
//                response.put("success",false);
//                response.put("message","数据传输错误");
//                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
//            }
//            List<Orders> orderlist = cordersService.checkCordersComplete(orders);
//            if(orderlist != null){
//                response.put("success",true);
//                response.put("message","查询成功");
//                response.put("data",orderlist);
//                return new ResponseEntity<>(response,HttpStatus.OK);
//
//            }else{
//                response.put("success",false);
//                response.put("message","查询失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    @PostMapping("/getOrders")
//    public ResponseEntity<Map<String,Object>> getOrders(@RequestBody Orders orders){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            if(orders == null){
//                response.put("success",false);
//                response.put("message","数据传输错误");
//                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
//            }
//            System.out.println(orders.getBtocId());
//            boolean result = cordersService.getOrders(orders);
//            if(result){
//                response.put("success",true);
//                response.put("message","登记成功");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","登记失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            e.printStackTrace();
//            response.put("success",false);
//            response.put("message","服务器错误：" + e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    @PostMapping("/commitjh")
//    public ResponseEntity<Map<String,Object>> commitjh(@RequestBody Orders orders){
//        Map<String,Object> response = new HashMap<>();
//        try {
//            if (orders == null) {
//                response.put("success", false);
//                response.put("message", "数据传输错误");
//                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
//            }
//            System.out.println(orders.getBtocId());
//            boolean result = cordersService.commitjh(orders);
//            if (result) {
//                response.put("success", true);
//                response.put("message", "登记成功");
//                return new ResponseEntity<>(response, HttpStatus.OK);
//            } else {
//                response.put("success", false);
//                response.put("message", "登记失败");
//                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            e.printStackTrace();
//            response.put("success",false);
//            response.put("message","服务器错误：" + e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    @PostMapping("/getCommitNum")
//    public ResponseEntity<Map<String,Object>> getCommitNum(@RequestBody Orders orders){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            if(orders == null){
//                response.put("success",false);
//                response.put("message","数据传输错误");
//                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
//            }
//            int result = cordersService.getCommitNum(orders);
//            if(result >= 0){
//                response.put("success",true);
//                response.put("message","查询成功");
//                response.put("data",result);
//                return new ResponseEntity<>(response,HttpStatus.OK);
//
//            }else{
//                response.put("success",false);
//                response.put("message","查询失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//
//        }
//    }
//    @PostMapping("/getJhLog")
//    public ResponseEntity<Map<String,Object>> getJhLog(@RequestBody Orders orders){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            List<Orders> Loglist = cordersService.getJhLog(orders);
//            if(Loglist != null){
//                response.put("success",true);
//                response.put("message","查询成功");
//                response.put("data",Loglist);
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","查询失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    //缺货
//    @PostMapping("/lackGoods")
//    public ResponseEntity<Map<String,Object>> lackGoods(@RequestBody Orders orders){
//        Map<String,Object> response = new HashMap<>();
//        try{
//            if(orders == null){
//                response.put("success",false);
//                response.put("message","数据传输错误");
//                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
//            }
//            boolean result = cordersService.lackGoods(orders);
//            if(result){
//                response.put("success",true);
//                response.put("message","登记成功");
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","登记失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//
//            }
//
//        }catch (Exception e){
//            e.printStackTrace();
//            response.put("success",false);
//            response.put("message","服务器错误：" + e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }
//    @PostMapping("/checkSkuStorage")
//    public ResponseEntity<Map<String,Object>> checkSkuStorage(@RequestBody Orders orders){
//        Map<String,Object> response = new HashMap<>();
//        if(orders == null){
//            response.put("success",false);
//            response.put("message","数据传输错误");
//            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
//        }
//        try{
//            List<Orders> result = cordersService.checkSkuStorage(orders);
//            if(result != null){
//                response.put("success",true);
//                response.put("message","查询成功");
//                response.put("data",result);
//                return new ResponseEntity<>(response,HttpStatus.OK);
//            }else{
//                response.put("success",false);
//                response.put("message","查询失败");
//                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
//            }
//        }catch (Exception e){
//            response.put("success",false);
//            response.put("message",e.getMessage());
//            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
//        }
//    }

}
