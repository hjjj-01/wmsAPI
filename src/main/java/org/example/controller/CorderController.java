package org.example.controller;


import com.mysql.cj.LicenseConfiguration;
import org.example.model.Orders;
import org.example.service.CordersService;
import org.example.service.ordersService;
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
@RequestMapping("/api/Corders")
public class CorderController {
    @Autowired
    private CordersService cordersService;
    //添加订单
    @PostMapping("/setCorders")
    public ResponseEntity<Map<String,Object>> addOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            
            boolean result = cordersService.addOrders(orders);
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
    @GetMapping("/checkCorders")
    public ResponseEntity<Map<String,Object>> checkOrders(){
        Map<String,Object> response = new HashMap<>();
        try{
                List<Orders> orderlist = cordersService.checkOrders();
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
    @GetMapping("/getLackGoods")
    public ResponseEntity<Map<String,Object>> getLackGoods(){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Orders> orderlist = cordersService.getLackGoods();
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
    //查询已完成订单
    @PostMapping("/checkCordersComplete")
    public ResponseEntity<Map<String,Object>> checkCordersComplete(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            List<Orders> orderlist = cordersService.checkCordersComplete(orders);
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
    @PostMapping("/getOrders")
    public ResponseEntity<Map<String,Object>> getOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            System.out.println(orders.getBtocId());
            boolean result = cordersService.getOrders(orders);
            if(result){
                response.put("success",true);
                response.put("message","登记成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","登记失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch (Exception e){
            e.printStackTrace();
            response.put("success",false);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/commitjh")
    public ResponseEntity<Map<String,Object>> commitjh(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try {
            if (orders == null) {
                response.put("success", false);
                response.put("message", "数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            System.out.println(orders.getBtocId());
            boolean result = cordersService.commitjh(orders);
            if (result) {
                response.put("success", true);
                response.put("message", "登记成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            } else {
                response.put("success", false);
                response.put("message", "登记失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch (Exception e){
            e.printStackTrace();
            response.put("success",false);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/getCommitNum")
    public ResponseEntity<Map<String,Object>> getCommitNum(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            int result = cordersService.getCommitNum(orders);
            if(result >= 0){
                response.put("success",true);
                response.put("message","查询成功");
                response.put("data",result);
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
    @PostMapping("/getJhLog")
    public ResponseEntity<Map<String,Object>> getJhLog(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String, Object> Loglist = cordersService.getJhLog(orders);
            if(Loglist != null){
                response.put("success",true);
                response.put("message","查询成功");
                response.put("data",Loglist);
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
    //缺货
    @PostMapping("/lackGoods")
    public ResponseEntity<Map<String,Object>> lackGoods(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            boolean result = cordersService.lackGoods(orders);
            if(result){
                response.put("success",true);
                response.put("message","登记成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","登记失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);

            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success",false);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    @PostMapping("/checkSkuStorage")
    public ResponseEntity<Map<String,Object>> checkSkuStorage(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        if(orders == null){
            response.put("success",false);
            response.put("message","数据传输错误");
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
        try{
            List<Orders> result = cordersService.checkSkuStorage(orders);
            if(result != null){
                response.put("success",true);
                response.put("message","查询成功");
                response.put("data",result);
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
    //查询C单拣货后台实时进度
    @PostMapping("/getJhMainView")
    public ResponseEntity<Map<String,Object>> getJhMainView(@RequestBody Orders orders){
        Map<String,Object> res = new HashMap<>();
        try{
            Map<String,Object> result = cordersService.getJhMainView(orders);
            if(result != null){
                res.put("success",true);
                res.put("message","查询成功");
                res.put("data",result);
                return new ResponseEntity<>(res,HttpStatus.OK);
            }else{
                res.put("success",false);
                res.put("message","查询失败");
                return new ResponseEntity<>(res,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch (Exception e){
            e.printStackTrace();
            res.put("success",false);
            res.put("message",e.getMessage());
            return new ResponseEntity<>(res,HttpStatus.BAD_REQUEST);
        }
    }
    @GetMapping("/getRepackInfo")
    public ResponseEntity<Map<String,Object>> getRepackInfo(@RequestParam("sku") String sku){
        Map<String,Object> res = new HashMap<>();
        try{
            List<Orders> result = cordersService.getRepackInfo(sku);
            if(result != null){
                res.put("success",true);
                res.put("message","查询成功");
                res.put("data",result);
                return new ResponseEntity<>(res,HttpStatus.OK);
            }else{
                res.put("success",false);
                res.put("message","查询失败");
                return new ResponseEntity<>(res,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch (Exception e){
            e.printStackTrace();
            res.put("success",false);
            res.put("message",e.getMessage());
            return new ResponseEntity<>(res,HttpStatus.BAD_REQUEST);
        }
    }

}
