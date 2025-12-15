package org.example.service;

import org.example.model.Photo;
import org.example.repository.PhotoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;


@Service
public class PhotoService {

    @Autowired
    private PhotoRepository photoRepository;

    // 从配置文件里读取路径
    @Value("${file.upload-dir}")
    private String uploadDir;
    //保存图片
    public Photo savePhoto(MultipartFile file,Integer logs_id,String person) throws IOException {
        // 创建目录,dir是目录
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        //保存图片
        String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
        File dest = new File(dir, fileName);
        file.transferTo(dest);

        // 保存数据库
        Photo photo = new Photo();
        photo.setFileName(fileName);
        photo.setFilePath(dest.getAbsolutePath());
        photo.setLogsId(logs_id);
        photo.setPerson(person);

        photoRepository.addPhoto(photo);
        return photo;
    }

    //获取图片路径列表
    public List<String> getPhotoPath(Integer logs_id,String person){
        return photoRepository.getPhotoPath(logs_id,person);
    }
    
    //根据图片路径获取图片文件
    public File getPhotoFile(String filePath) {
        return new File(filePath);
    }
}
