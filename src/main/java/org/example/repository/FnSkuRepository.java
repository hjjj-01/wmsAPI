package org.example.repository;

import org.example.model.FnSku;
import org.example.model.Lend;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class FnSkuRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;
    public List<FnSku> fnChangeSku(FnSku fnSku){
        String sql = "select * from fn_sku_table where fn_code = ?";
        return jdbcTemplate.query(sql,new Object[]{fnSku.getFnCode()},(rs,rowNum)->{
            FnSku f = new FnSku();
            f.setFnCode(rs.getString("fn_code"));
            f.setSkuCode(rs.getString("sku_code"));
            f.setSpuCode(rs.getString("spu_code"));
            f.setSpuName(rs.getString("spu_name"));
            f.setSkuName(rs.getString("sku_name"));
            return f;
        });
    }
}
