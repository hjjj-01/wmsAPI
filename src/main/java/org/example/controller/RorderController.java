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
    /** 接口说明：新增维修订单；HTTP：POST /api/repair/setOrders。 */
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
    /** 接口说明：YY维修新增订单；HTTP：POST /api/repair/YY_setOrders。 */
    @PostMapping("/YY_setOrders")
    public ResponseEntity<Map<String,Object>> YY_addOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }

            boolean result = rordersService.YY_addOrders(orders);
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
    /** 接口说明：HC维修新增订单；HTTP：POST /api/repair/HC_setOrders。 */
    @PostMapping("/HC_setOrders")
    public ResponseEntity<Map<String,Object>> HC_addOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            if(orders == null){
                response.put("success",false);
                response.put("message","数据传输错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }

            boolean result = rordersService.HC_addOrders(orders);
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
    /** 接口说明：查询维修日志；HTTP：POST /api/repair/checkLogs。 */
    @PostMapping("/checkLogs")
    public ResponseEntity<Map<String,Object>> checkOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
                Map<String,Object> orderlist = rordersService.checkLogs(orders);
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
    /** 接口说明：HC查询维修日志；HTTP：POST /api/repair/HC_checkLogs。 */
    @PostMapping("/HC_checkLogs")
    public ResponseEntity<Map<String,Object>> HC_checkOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String,Object> orderlist = rordersService.HC_checkLogs(orders);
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
    /** 接口说明：YY查询维修日志；HTTP：POST /api/repair/YY_checkLogs。 */
    @PostMapping("/YY_checkLogs")
    public ResponseEntity<Map<String,Object>> YY_checkOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String,Object> orderlist = rordersService.YY_checkLogs(orders);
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
    /** 接口说明：提交质检多装记录；HTTP：POST /api/repair/QCCommit/more。 */
    @PostMapping("/QCCommit/more")
    public ResponseEntity<Map<String,Object>> QCCommit_more(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            String result = rordersService.QCCommit(orders,"more");
            if(result != null){
                response.put("success",true);
                response.put("code",200);
                response.put("message","提交成功");
                response.put("data",result);
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","提交失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    /** 接口说明：提交质检不良记录；HTTP：POST /api/repair/QCCommit/bad。 */
    @PostMapping("/QCCommit/bad")
    public ResponseEntity<Map<String,Object>> QCCommit_bad(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            String result = rordersService.QCCommit(orders,"bad");
            if(result != null){
                response.put("success",true);
                response.put("message","提交成功");
                response.put("data",result);
                response.put("code",200);
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","提交失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }

    /** 接口说明：查询多装列表；HTTP：POST /api/repair/checkMoreList。 */
    @PostMapping("/checkMoreList")
    public ResponseEntity<Map<String,Object>> checkMoreList(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String,Object> orderlist = rordersService.checkMoreList(orders);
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
    /** 接口说明：导出质检列表；HTTP：POST /api/repair/checkExportList。 */
    @PostMapping("/checkExportList")
    public ResponseEntity<Map<String,Object>> checkExportList(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Orders> orderlist = rordersService.checkExportList(orders);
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
    /** 接口说明：查询多装明细；HTTP：POST /api/repair/checkMoreDetail。 */
    @PostMapping("/checkMoreDetail")
    public ResponseEntity<Map<String,Object>> checkMoreDetail(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Orders> orderlist = rordersService.checkMoreDetail(orders);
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
    /** 接口说明：完成多装处理；HTTP：POST /api/repair/completeMore。 */
    @PostMapping("/completeMore")
    public ResponseEntity<Map<String,Object>> completeMore(@RequestBody List<Orders> orderslist){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = rordersService.completeMore(orderslist);
            if(result){
                response.put("success",true);
                response.put("message","操作成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","操作失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    /** 接口说明：完成多装删除；HTTP：POST /api/repair/completeDelMore。 */
    @PostMapping("/completeDelMore")
    public ResponseEntity<Map<String,Object>> completeDelMore(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = rordersService.completeDelMore(orders);
            if(result){
                response.put("success",true);
                response.put("message","操作成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else{
                response.put("success",false);
                response.put("message","操作失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    /** 接口说明：查询多装数据库视图；HTTP：POST /api/repair/checkMoreDbView。 */
    @PostMapping("/checkMoreDbView")
    public ResponseEntity<Map<String,Object>> checkMoreDbView(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Orders> orderlist = rordersService.checkMoreDbView(orders);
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
    /** 接口说明：查询维修订单；HTTP：POST /api/repair/getRepairOrders。 */
    @PostMapping("/getRepairOrders")
    public ResponseEntity<Map<String,Object>> getRepairOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            List<Orders> orderlist = rordersService.getRepairOrders(orders);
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
        }catch(Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    /** 接口说明：提交不良订单；HTTP：POST /api/repair/commitBadOrders。 */
    @PostMapping("/commitBadOrders")
    public ResponseEntity<Map<String,Object>> commitBadOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            String result = rordersService.commitBadOrders(orders);
            if(result != null){
                response.put("success",true);
                response.put("message","操作成功");
                response.put("data",result);
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else
                response.put("success",false);
                response.put("message","操作失败");
                return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    /** 接口说明：完成不良订单；HTTP：POST /api/repair/completeBadOrders。 */
    @PostMapping("/completeBadOrders")
    public ResponseEntity<Map<String,Object>> completeBadOrders(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            boolean result = rordersService.completeBadOrders(orders);
            if(result){
                response.put("success",true);
                response.put("message","操作成功");
                return new ResponseEntity<>(response,HttpStatus.OK);
            }else
                response.put("success",false);
            response.put("message","操作失败");
            return new ResponseEntity<>(response,HttpStatus.INTERNAL_SERVER_ERROR);
        }catch (Exception e){
            response.put("success",false);
            response.put("message",e.getMessage());
            return new ResponseEntity<>(response,HttpStatus.BAD_REQUEST);
        }

    }
    /** 接口说明：查询不良订单视图；HTTP：POST /api/repair/checkBadOrdersView。 */
    @PostMapping("/checkBadOrdersView")
    public ResponseEntity<Map<String,Object>> checkBadOrdersView(@RequestBody Orders orders){
        Map<String,Object> response = new HashMap<>();
        try{
            Map<String,Object> orderlist = rordersService.checkBadOrdersView(orders);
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
        }catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }


}
