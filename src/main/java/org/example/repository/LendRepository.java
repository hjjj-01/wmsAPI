package org.example.repository;

import org.example.model.Lend;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class LendRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;
    public int borrow(Lend lend){
        String sql = "INSERT INTO lend_table (user_name,item_name,create_time,quantity,complete) VALUES (?,?,?,?,?)";
        return jdbcTemplate.update(sql,lend.getUserName(),lend.getItemName(),lend.getCreateTime(),lend.getQuantity(),1);
    }

    public int outBorrow(Lend lend){
        String sql = "INSERT INTO out_lend_table (user_name,item_name,create_time,quantity,complete,floor) VALUES (?,?,?,?,?,?)";
        return jdbcTemplate.update(sql,lend.getUserName(),lend.getItemName(),lend.getCreateTime(),lend.getQuantity(),1,lend.getFloor());
    }

    public List<Lend> getRecordList(Lend lend){
        String sql = "SELECT * FROM lend_table WHERE user_name = ?  AND complete = 1";
        return jdbcTemplate.query(sql,new Object[]{lend.getUserName()},(rs,rowNum)->{
            Lend l = new Lend();
            l.setId(rs.getInt("lend_id"));
            l.setUserName(rs.getString("user_name"));
            l.setItemName(rs.getString("item_name"));
            l.setCreateTime(rs.getString("create_time"));
            l.setQuantity(rs.getInt("quantity"));
            l.setComplete(rs.getInt("complete"));
            return l;
        });
    }
    public List<Lend> getOutRecordList(Lend lend){
        String sql = "SELECT * FROM out_lend_table WHERE user_name = ?  AND complete = 1";
        return jdbcTemplate.query(sql,new Object[]{lend.getUserName()},(rs,rowNum)->{
            Lend l = new Lend();
            l.setId(rs.getInt("lend_id"));
            l.setUserName(rs.getString("user_name"));
            l.setItemName(rs.getString("item_name"));
            l.setCreateTime(rs.getString("create_time"));
            l.setQuantity(rs.getInt("quantity"));
            l.setComplete(rs.getInt("complete"));
            return l;
        });
    }
    public int returnLend(Lend lend){
        String sql = "UPDATE lend_table SET complete = 2 WHERE lend_id = ?";
        return jdbcTemplate.update(sql,lend.getId());
    }

    public int outReturnLend(Lend lend){
        String sql = "UPDATE out_lend_table SET complete = 2 WHERE lend_id = ?";
        return jdbcTemplate.update(sql,lend.getId());
    }

    public Map<String,Object> adminGetRecordList(Lend lend,int offset){
        StringBuilder sql = new StringBuilder("SELECT * FROM lend_table WHERE 1=1");
        StringBuilder countSql = new StringBuilder("SELECT count(*) FROM lend_table WHERE 1=1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(lend.getUserName()!=null && !lend.getUserName().isEmpty()){
            sql.append(" AND user_name = ?");
            countSql.append(" AND user_name = ?");
            params.add(lend.getUserName());
            countParams.add(lend.getUserName());
        }
        if(lend.getItemName()!=null && !lend.getItemName().isEmpty()){
            sql.append(" AND item_name = ?");
            countSql.append(" AND item_name = ?");
            params.add(lend.getItemName());
            countParams.add(lend.getItemName());
        }
        if(lend.getComplete()!=null){
            sql.append(" AND complete = ?");
            countSql.append(" AND complete = ?");
            params.add(lend.getComplete());
            countParams.add(lend.getComplete());
        }

        sql.append(" LIMIT ?,?");
        params.add(offset);
        params.add(lend.getPageSize());

        int total = jdbcTemplate.queryForObject(countSql.toString(),countParams.toArray(),Integer.class);
        List<Lend> list = jdbcTemplate.query(sql.toString(),params.toArray(),(rs,rowNum)->{
            Lend l = new Lend();
            l.setId(rs.getInt("lend_id"));
            l.setUserName(rs.getString("user_name"));
            l.setItemName(rs.getString("item_name"));
            l.setCreateTime(rs.getString("create_time"));
            l.setQuantity(rs.getInt("quantity"));
            l.setComplete(rs.getInt("complete"));
            return l;
        });
        Map<String,Object> result = new HashMap<>();
        result.put("total",total);
        result.put("list",list);
        return result;
    }
    public Map<String,Object> adminGetOutRecordList(Lend lend,int offset){
        StringBuilder sql = new StringBuilder("SELECT * FROM out_lend_table WHERE 1=1");
        StringBuilder countSql = new StringBuilder("SELECT count(*) FROM out_lend_table WHERE 1=1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        if(lend.getUserName()!=null && !lend.getUserName().isEmpty()){
            sql.append(" AND user_name = ?");
            countSql.append(" AND user_name = ?");
            params.add(lend.getUserName());
            countParams.add(lend.getUserName());
        }
        if(lend.getItemName()!=null && !lend.getItemName().isEmpty()){
            sql.append(" AND item_name = ?");
            countSql.append(" AND item_name = ?");
            params.add(lend.getItemName());
            countParams.add(lend.getItemName());
        }
        if(lend.getComplete()!=null){
            sql.append(" AND complete = ?");
            countSql.append(" AND complete = ?");
            params.add(lend.getComplete());
            countParams.add(lend.getComplete());
        }

        sql.append(" LIMIT ?,?");
        params.add(offset);
        params.add(lend.getPageSize());

        int total = jdbcTemplate.queryForObject(countSql.toString(),countParams.toArray(),Integer.class);
        List<Lend> list = jdbcTemplate.query(sql.toString(),params.toArray(),(rs,rowNum)->{
            Lend l = new Lend();
            l.setId(rs.getInt("lend_id"));
            l.setUserName(rs.getString("user_name"));
            l.setItemName(rs.getString("item_name"));
            l.setCreateTime(rs.getString("create_time"));
            l.setQuantity(rs.getInt("quantity"));
            l.setComplete(rs.getInt("complete"));
            l.setFloor(rs.getString("floor"));
            return l;
        });
        Map<String,Object> result = new HashMap<>();
        result.put("total",total);
        result.put("list",list);
        return result;
    }
}
