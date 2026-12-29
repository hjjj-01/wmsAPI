package org.example.controller;


import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.Interview;
import org.example.service.InterviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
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
@RequestMapping("/api/hr")
public class InterviewController {
    @Autowired
    private InterviewService interviewService;
    //提交面试记录
    @PostMapping("/commitInterview")
    /**
     * POST /api/hr/commitInterview：提交求职者面试记录。
     */
    public ResponseEntity<Map<String, Object>> commitInterview(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            boolean result = interviewService.commitInterview(interview);
            if(result){
                response.put("success", true);
                response.put("message", "提交成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "提交失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "提交失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }

    }
    @PostMapping("/userLogin")
    /**
     * POST /api/hr/userLogin：验证招聘业务用户登录信息。
     */
    public ResponseEntity<Map<String, Object>> userLogin(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            boolean result = interviewService.userLogin(interview);
            if(result){
                response.put("success", true);
                response.put("message", "登录成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "登录失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "登录失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }

    }
    //获取求职列表-未完成
    @PostMapping("/getCommitList")
    /**
     * POST /api/hr/getCommitList：查询尚未完成的求职面试列表。
     */
    public ResponseEntity<Map<String, Object>> getCommitList(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            String userName = interview.getUserName();
            System.out.println(userName);
            List<Interview> result = new ArrayList<>();
            if(userName.equals("尹海燕")){
                result = interviewService.getCommitListAll();
            }else {
                result = interviewService.getCommitList(interview);
            }
            if(result!=null){
                response.put("success", true);
                response.put("message", "加载成功");
                response.put("data", result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "加载失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "加载失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }

    }
    //获取求职列表-已完成
    @PostMapping("/getCompleteList")
    /**
     * POST /api/hr/getCompleteList：查询已完成的求职面试列表。
     */
    public ResponseEntity<Map<String, Object>> getCompleteList(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            String userName = interview.getUserName();
            System.out.println(userName);
            List<Interview> result = new ArrayList<>();
            if(userName.equals("尹海燕")){
                result = interviewService.getCompleteListAll();
            }else {
                result = interviewService.getCompleteList(interview);
            }
            if(result!=null){
                response.put("success", true);
                response.put("message", "加载成功");
                response.put("data", result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "加载失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "加载失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }

    }
    //得到未结束详细信息
    @PostMapping("/getDetailData")
    /**
     * POST /api/hr/getDetailData：查询未结束面试的详细信息。
     */
    public ResponseEntity<Map<String, Object>> getDetailData(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            List<Interview> result = interviewService.getDetailData(interview);
            if(result!=null){
                response.put("success", true);
                response.put("message", "加载成功");
                response.put("data", result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "加载失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "加载失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }

    }
    //得到完成详细信息
    @PostMapping("/getCompleteDetailData")
    /**
     * POST /api/hr/getCompleteDetailData：查询已完成面试的详细信息。
     */
    public ResponseEntity<Map<String, Object>> getCompleteDetailData(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            List<Interview> result = interviewService.getCompleteDetailData(interview);
            if(result!=null){
                response.put("success", true);
                response.put("message", "加载成功");
                response.put("data", result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "加载失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "加载失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }

    }
    //推送主管
    @PostMapping("/pushInterview")
    /**
     * POST /api/hr/pushInterview：将面试记录推送给主管处理。
     */
    public ResponseEntity<Map<String, Object>> pushInterview(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            boolean result = interviewService.pushInterview(interview);
            if(result){
                response.put("success", true);
                response.put("message", "推送成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "推送失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "加载失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }

    }
    //提交评语
    @PostMapping("/commitRemark")
    /**
     * POST /api/hr/commitRemark：提交面试评语。
     */
    public ResponseEntity<Map<String, Object>> commitRemark(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            boolean result = interviewService.commitRemark(interview);
            if(result){
                response.put("success", true);
                response.put("message", "提交成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "提交失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "加载失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    //提交试岗结果
    @PostMapping("/commitProbation")
    /**
     * POST /api/hr/commitProbation：提交求职者试岗结果。
     */
    public ResponseEntity<Map<String, Object>> commitProbation(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            boolean result = interviewService.commitProbation(interview);
            if(result){
                response.put("success", true);
                response.put("message", "提交成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "提交失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "加载失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    @PostMapping("/startProbation")
    /**
     * POST /api/hr/startProbation：开始记录求职者试岗过程。
     */
    public ResponseEntity<Map<String, Object>> startProbation(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            boolean result = interviewService.startProbation(interview);
            if(result){
                response.put("success", true);
                response.put("message", "提交成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "提交失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "加载失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    @PostMapping("/endProbation")
    /**
     * POST /api/hr/endProbation：结束求职者试岗过程记录。
     */
    public ResponseEntity<Map<String, Object>> endProbation(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            boolean result = interviewService.endProbation(interview);
            if(result){
                response.put("success", true);
                response.put("message", "提交成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "提交失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "加载失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    @PostMapping("/outInterview")
    /**
     * POST /api/hr/outInterview：登记求职者退出面试。
     */
    public ResponseEntity<Map<String, Object>> outInterview(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            boolean result = interviewService.outInterview(interview);
            if(result){
                response.put("success", true);
                response.put("message", "提交成功");
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "提交失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "加载失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    @PostMapping("/checkAllRecord")
    /**
     * POST /api/hr/checkAllRecord：汇总查询求职者的全部面试记录状态。
     */
    public ResponseEntity<Map<String, Object>> checkAllRecord(@RequestBody Interview interview) {
        Map<String, Object> response = new HashMap<>();
        try{
            Map<String, Object> result = interviewService.checkAllRecord(interview);
            if(result!=null){
                response.put("success", true);
                response.put("message", "加载成功");
                response.put("data", result);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }else {
                response.put("success", false);
                response.put("message", "加载失败");
                return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
            }

        }catch (Exception e){
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "加载失败:"+e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }

    }

    @Value("${wx.appid}")
    private String appid;
    @Value("${wx.secret}")
    private String secret;
    @Autowired
    private RestTemplate restTemplate;
    //获取openid
    @PostMapping("/getOpenid")
    /**
     * POST /api/hr/getOpenid：使用微信登录凭证换取 OpenID。
     */
    public Map<String, Object> getOpenid(@RequestBody Map<String, String> param) {
        String code = param.get("code");
        String url = "https://api.weixin.qq.com/sns/jscode2session?appid=" + appid + "&secret=" + secret
                + "&js_code=" + code
                + "&grant_type=authorization_code";

        String result = restTemplate.getForObject(url, String.class);

        ObjectMapper mapper = new ObjectMapper();
        Map<String, Object> map = new HashMap<>();

        try {
            map = mapper.readValue(result, Map.class);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return map;
    }



}
