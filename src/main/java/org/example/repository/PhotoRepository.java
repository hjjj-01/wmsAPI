package org.example.repository;

import org.example.model.Photo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PhotoRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public int addPhoto(Photo photo) {
        String sql = "INSERT INTO photo_table2 (file_name, file_path,logs_id,person) VALUES (?, ?, ?, ?)";
        return jdbcTemplate.update(sql,
                photo.getFileName(),
                photo.getFilePath(),
                photo.getLogsId(),
                photo.getPerson());
    }
    public List<String> getPhotoPath(Integer logs_id,String person){
        String sql = "select file_path from storage_photo_stock_view where logs_id = ? and person = ?";
        return jdbcTemplate.queryForList(sql, new Object[]{logs_id, person}, String.class);
    }
}
