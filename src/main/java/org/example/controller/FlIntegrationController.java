package org.example.controller;

import org.example.DTO.FlShortageSolutionRequest;
import org.example.service.AccessoriesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/fl/integration")
public class FlIntegrationController {
    private static final Logger logger = LoggerFactory.getLogger(FlIntegrationController.class);

    private final AccessoriesService accessoriesService;
    private final String callbackToken;

    public FlIntegrationController(
            AccessoriesService accessoriesService,
            @Value("${feishu.fl-shortage-callback.token:}") String callbackToken) {
        this.accessoriesService = accessoriesService;
        this.callbackToken = callbackToken == null ? "" : callbackToken.trim();
    }

    @PostMapping("/shortage-solution")
    public ResponseEntity<?> updateShortageSolution(
            @RequestHeader(value = "X-FL-Callback-Token", required = false) String headerToken,
            @RequestBody FlShortageSolutionRequest request) {
        Map<String, Object> response = new HashMap<>();
        if(callbackToken.isEmpty()){
            response.put("code", 503);
            response.put("message", "缺料处理方案回调尚未配置鉴权密钥");
            return new ResponseEntity<>(response, HttpStatus.SERVICE_UNAVAILABLE);
        }

        String requestToken = headerToken;
        if((requestToken == null || requestToken.trim().isEmpty()) && request != null){
            requestToken = request.getToken();
        }
        if(!tokenMatches(requestToken)){
            response.put("code", 401);
            response.put("message", "鉴权失败");
            return new ResponseEntity<>(response, HttpStatus.UNAUTHORIZED);
        }

        try {
            if(request == null){
                throw new IllegalArgumentException("请求内容不能为空");
            }
            String unexpectedSituation = accessoriesService.updateShortageSolution(
                    request.getSourceNo(), request.getSolution());
            response.put("code", 200);
            response.put("message", "生产单特殊情况更新成功");
            response.put("sourceNo", request.getSourceNo() == null ? "" : request.getSourceNo().trim());
            response.put("unexpectedSituation", unexpectedSituation);
            return new ResponseEntity<>(response, HttpStatus.OK);
        }catch (IllegalArgumentException e){
            response.put("code", 400);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }catch (IllegalStateException e){
            response.put("code", 409);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.CONFLICT);
        }catch (Exception e){
            logger.error("[/api/fl/integration/shortage-solution] 执行异常", e);
            response.put("code", 500);
            response.put("message", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private boolean tokenMatches(String requestToken){
        if(requestToken == null){
            return false;
        }
        return MessageDigest.isEqual(
                callbackToken.getBytes(StandardCharsets.UTF_8),
                requestToken.trim().getBytes(StandardCharsets.UTF_8));
    }
}
