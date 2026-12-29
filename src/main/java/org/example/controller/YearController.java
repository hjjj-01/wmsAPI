    package org.example.controller;


import org.example.model.Orders;
import org.example.service.YearService;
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
@RequestMapping("/api/Year")
public class YearController {
    @Autowired
    private YearService yearService;
    /** 接口说明：HC添加用户；HTTP：POST /api/Year/hc/addUser。 */
    @PostMapping("/hc/addUser") //添加库位订单
    public ResponseEntity<Map<String,Object>> hcAddUser(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders.getPerson().trim().isEmpty() || orders.getPerson() == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            boolean result = yearService.hcAddUser(orders);
            if(result){
                response.put("success",true);
                response.put("message","登录成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","登录失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch(Exception e){
            e.printStackTrace();
            response.put("success",false);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    /** 接口说明：HC查询用户；HTTP：POST /api/Year/hc/getUser。 */
    @PostMapping("/hc/getUser")
    public ResponseEntity<Map<String,Object>> hcGetUser(){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Orders> result = yearService.hcGetUser();
            if(result != null){
                response.put("success",true);
                response.put("message","获取成功");
                response.put("data",result);
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","取单失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：PD添加用户；HTTP：POST /api/Year/pd/addUser。 */
    @PostMapping("/pd/addUser") //添加库位订单
    public ResponseEntity<Map<String,Object>> pdAddUser(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders.getPerson().trim().isEmpty() || orders.getPerson() == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            boolean result = yearService.pdAddUser(orders);
            if(result){
                response.put("success",true);
                response.put("message","登录成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","登录失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch(Exception e){
            e.printStackTrace();
            response.put("success",false);
            response.put("message","服务器错误：" + e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：PD查询用户；HTTP：POST /api/Year/pd/getUser。 */
    @PostMapping("/pd/getUser")
    public ResponseEntity<Map<String,Object>> pdGetUser(){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Orders> result = yearService.pdGetUser();
            if(result != null){
                response.put("success",true);
                response.put("message","获取成功");
                response.put("data",result);
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","获取失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：查询不良用户；HTTP：POST /api/Year/pd/getBadUsers。 */
    @PostMapping("/pd/getBadUsers")
    public ResponseEntity<Map<String,Object>> getBadUsers(){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Orders> result = yearService.getBadUsers();
            if(result != null){
                response.put("success",true);
                response.put("message","获取成功");
                response.put("data",result);
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","获取失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：完成良品任务；HTTP：POST /api/Year/pd/GoodComplete。 */
    @PostMapping("/pd/GoodComplete")
    public ResponseEntity<Map<String,Object>> GoodComplete(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = yearService.GoodComplete(orders);
            if(result){
                response.put("success",true);
                response.put("message","抽取成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","抽取失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：完成不良任务；HTTP：POST /api/Year/pd/BadComplete。 */
    @PostMapping("/pd/BadComplete")
    public ResponseEntity<Map<String,Object>> BadComplete(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = yearService.BadComplete(orders);
            if(result){
                response.put("success",true);
                response.put("message","抽取成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","抽取失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：完成商品任务；HTTP：POST /api/Year/pd/GoodsComplete。 */
    @PostMapping("/pd/GoodsComplete")
    public ResponseEntity<Map<String,Object>> GoodsComplete(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            System.out.println(orders.getPerson());
            boolean result = yearService.GoodsComplete(orders);
            if(result){
                response.put("success",true);
                response.put("message","抽取成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","抽取失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：HC设置用户；HTTP：POST /api/Year/hc/setUser。 */
    @PostMapping("/hc/setUser")
    public ResponseEntity<Map<String,Object>> hc_setUser(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            System.out.println(orders.getPerson());
            boolean result = yearService.hc_setUser(orders);
            if(result){
                response.put("success",true);
                response.put("message","抽取成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","抽取失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：重置大货用户；HTTP：POST /api/Year/pd/resetBig。 */
    @PostMapping("/pd/resetBig")
    public ResponseEntity<Map<String,Object>> resetBig(){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = yearService.resetBig();
            if(result){
                response.put("success",true);
                response.put("message","抽取成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","抽取失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：重置大货不良用户；HTTP：POST /api/Year/pd/resetBigBad。 */
    @PostMapping("/pd/resetBigBad")
    public ResponseEntity<Map<String,Object>> resetBigBad(){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = yearService.resetBigBad();
            if(result){
                response.put("success",true);
                response.put("message","抽取成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","抽取失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：删除大货用户；HTTP：POST /api/Year/pd/delBigUser。 */
    @PostMapping("/pd/delBigUser")
    public ResponseEntity<Map<String,Object>> delBigUser(){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = yearService.delBigUser();
            if(result){
                response.put("success",true);
                response.put("message","抽取成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","抽取失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：HC重置大货用户；HTTP：POST /api/Year/hc/resetBig。 */
    @PostMapping("/hc/resetBig")
    public ResponseEntity<Map<String,Object>> HCresetBig(){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = yearService.HCresetBig();
            if(result){
                response.put("success",true);
                response.put("message","抽取成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","抽取失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：HC删除大货用户；HTTP：POST /api/Year/hc/delBigUser。 */
    @PostMapping("/hc/delBigUser")
    public ResponseEntity<Map<String,Object>> HCdelBigUser(){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = yearService.HCdelBigUser();
            if(result){
                response.put("success",true);
                response.put("message","抽取成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","抽取失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }

    /** 接口说明：查询用户；HTTP：POST /api/Year/pd/selectUser。 */
    @PostMapping("/pd/selectUser")
    public ResponseEntity<Map<String,Object>> selectUser(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try {
            boolean result = yearService.selectUser(orders);
            if(result){
                response.put("success",true);
                response.put("message","账号存在");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","账号不存在");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch (Exception e){
            response.put("success",false);
            response.put("message","查询失败");
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }
    }
    /** 接口说明：查询项目列表；HTTP：POST /api/Year/pd/getProgramList。 */
    @PostMapping("/pd/getProgramList")
    public ResponseEntity<Map<String,Object>> getProgramList(){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Orders> result = yearService.getProgramList();
            if(!result.isEmpty()){
                response.put("success",true);
                response.put("message","查询成功");
                response.put("data",result);
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","查询失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        } catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    /** 接口说明：设置投票；HTTP：POST /api/Year/pd/voteSet。 */
    @PostMapping("/pd/voteSet")
    public ResponseEntity<Map<String,Object>> voteSet(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = yearService.voteSet(orders);
            if(result){
                response.put("success",true);
                response.put("message","设置成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","设置失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    /** 接口说明：查询项目总数；HTTP：POST /api/Year/pd/getProgramAllnum。 */
    @PostMapping("/pd/getProgramAllnum")
    public ResponseEntity<Map<String,Object>> getProgramAllnum(){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Orders> result = yearService.getProgramAllnum();
            if(result != null){
                response.put("success",true);
                response.put("message","查询成功");
                response.put("data",result);
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "查询失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }


}
