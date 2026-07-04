package org.example.repository;

import org.example.model.Wps;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class WpsRepository {
    @Autowired
    private  JdbcTemplate jdbcTemplate;

    public int upload(Wps wps){
        String sql = "insert into wps_table (fba_no,all_num,isStatus) values (?,?,?)";
        return jdbcTemplate.update(sql,wps.getFbaNo(),wps.getAllNum(),0);
    }

//    public List<Wps> download(Wps wps){
//        String sql = "select * from wps_table where isStatus = 0";
//        return
//    }

}
