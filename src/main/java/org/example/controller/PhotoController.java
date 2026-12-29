package org.example.controller;

import org.example.model.Photo;
import org.example.service.PhotoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;

@CrossOrigin(
        origins = "*",
        methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.OPTIONS},
        allowedHeaders = "*",
        allowCredentials = "false",
        maxAge = 3600
)
@RestController
@RequestMapping("/photo")
public class PhotoController {

    @Autowired
    private PhotoService photoService;

    // 接收前端 FormData 里的文件字段 "photo"
    /** 接口说明：上传照片；HTTP：POST /photo/setPhoto。 */
    @PostMapping("/setPhoto")
    public ResponseEntity<Map<String, Object>> addPhoto(
            @RequestParam("photo") MultipartFile file,
            @RequestParam("logs_id") Integer logs_id,
            @RequestParam("person") String person
    ) {
        Map<String, Object> response = new HashMap<>();
        try {
            // 调用 service 保存文件
            Photo saved = photoService.savePhoto(file,logs_id, person);

            response.put("success", true);
            response.put("message", "上传成功");
            response.put("data", saved); // 返回数据库记录信息
            return new ResponseEntity<>(response, HttpStatus.OK);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "上传失败: " + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    //得到图片
    /** 接口说明：获取照片；HTTP：POST /photo/getPhoto。 */
    @PostMapping("/getPhoto")
    public ResponseEntity<Map<String, Object>> getPhoto(@RequestBody Map<String, Object> requestBody) {
        Map<String, Object> response = new HashMap<>();
        try{
            // 获取参数
            Integer logs_id = null;
            String person = null;
            try {
                Object logsIdValue = requestBody.get("logs_id");
                if (logsIdValue instanceof Number) {
                    logs_id = ((Number) logsIdValue).intValue();
                } else {
                    logs_id = Integer.parseInt(logsIdValue.toString());
                }
                person = requestBody.get("person") != null ? requestBody.get("person").toString() : "";
            } catch (Exception e) {
                response.put("success", false);
                response.put("message", "参数格式错误");
                return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
            }
            
            // 调用service获取图片路径列表
            List<String> photoPaths = photoService.getPhotoPath(logs_id, person);
            if (photoPaths == null || photoPaths.isEmpty()) {
                response.put("success", false);
                response.put("message", "未找到图片");
                return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
            }
            
            // 存储所有图片的Base64编码和相关信息
            List<Map<String, String>> photos = new LinkedList<>();
            
            for (String filePath : photoPaths) {
                File file = photoService.getPhotoFile(filePath);
                if (file.exists()) {
                    try {
                        // 读取文件内容并转换为Base64
                        byte[] fileContent = Files.readAllBytes(file.toPath());
                        String base64Image = Base64.getEncoder().encodeToString(fileContent);
                        
                        // 获取文件类型
                        String contentType = Files.probeContentType(file.toPath());
                        if (contentType == null) contentType = "application/octet-stream";
                        
                        // 创建图片信息对象
                        Map<String, String> photoInfo = new HashMap<>();
                        photoInfo.put("name", file.getName());
                        photoInfo.put("contentType", contentType);
                        photoInfo.put("base64", base64Image);
                        
                        photos.add(photoInfo);
                    } catch (Exception ignored) {
                        // 忽略单个图片处理错误，继续处理下一张
                    }
                }
            }
            
            // 构建响应
            response.put("success", true);
            response.put("message", "获取图片成功");
            response.put("photos", photos);
            response.put("total", photos.size());
            
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "服务器内部错误");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
