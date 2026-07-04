package org.example.repository;

import org.example.model.Repack;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class RepackRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public boolean verify(Repack repack){
        String sql = "insert into repack_order_table (box_code,delivery_order_code,verify_time) values (?,?,?)";
        int affect =  jdbcTemplate.update(sql,repack.getBoxCode(),repack.getDeliveryOrderCode(),repack.getVerifyTime());
        return affect>0;
    }

    public Map<String,Object> selectRecord(Repack repack,Integer offset){
        StringBuilder sql = new StringBuilder("select * from repack_order_table where 1=1 ");
        StringBuilder countSql = new StringBuilder("select count(*) from repack_order_table where 1=1 ");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(repack.getDeliveryOrderCode() != null && !repack.getDeliveryOrderCode().isEmpty()){
            sql.append(" and delivery_order_code = ? ");
            countSql.append(" and delivery_order_code = ? ");
            params.add(repack.getDeliveryOrderCode());
            countParams.add(repack.getDeliveryOrderCode());
        }

        sql.append(" limit ?,?");
        params.add(offset);
        params.add(repack.getPageSize());

        int total = jdbcTemplate.queryForObject(countSql.toString(),countParams.toArray(),Integer.class);
        List<Repack> list = jdbcTemplate.query(sql.toString(),params.toArray(),(rs,rowNum)->{
            Repack r = new Repack();
            r.setBoxCode(rs.getString("box_code"));
            r.setDeliveryOrderCode(rs.getString("delivery_order_code"));
            r.setVerifyTime(rs.getString("verify_time"));
            return r;
        });

        Map<String,Object> result = new HashMap<>();
        result.put("total",total);
        result.put("data",list);
        return result;
    }

    public boolean completeVerify(Repack repack){
        String sql = "update repack_order_table set create_operator = ? where delivery_order_code = ?";
        return jdbcTemplate.update(sql,repack.getCreateOperator(),repack.getDeliveryOrderCode())>0;
    }
}
