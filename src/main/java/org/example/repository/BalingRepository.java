package org.example.repository;

import org.example.model.Baling;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class BalingRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;
    public List<Baling> selectAccessorieslList(Baling baling){
        String sql = "select * from yb_accessories_table where complete = 1";
        return jdbcTemplate.query(sql,(rs, rowNum)->{
            Baling b = new Baling();
            b.setAccessoriesId(rs.getInt("yb_accessories_id"));
            b.setAccessoriesName(rs.getString("accessories_name"));
            b.setStorageNumber(rs.getString("storage_number"));
            b.setThreshold(rs.getInt("threshold"));
            b.setRemark(rs.getString("remark"));
            b.setCreateTime(rs.getString("create_time"));
            b.setCreateOperator(rs.getString("create_operator"));
            return b;
        });
    }
    public List<Baling> selectDeviceList(Baling baling){
        String sql = "select * from yb_device_table where complete = 1";
        return jdbcTemplate.query(sql,(rs, rowNum)->{
            Baling b = new Baling();
            b.setYbDeviceId(rs.getInt("yb_device_id"));
            b.setDeviceNo(rs.getInt("device_no"));
            b.setCylinderSpec(rs.getString("cylinder_spec"));
            b.setOperator(rs.getString("operator"));
            b.setBrand(rs.getString("brand"));
            b.setIsSafety(rs.getString("is_safety"));
            b.setRemark(rs.getString("remark"));
            b.setCreateTime(rs.getString("create_time"));
            b.setCreateOperator(rs.getString("create_operator"));
            return b;
        });
    }
    public int addRepairRecord(Baling baling){
        String sql = "insert into yb_repair_table (device_no, bad_reason,repair_record, remark, create_time, create_operator,use_num,complete) values (?,?,?,?,?,?,?,?)";
        return jdbcTemplate.update(sql,baling.getDeviceNo(),baling.getBadReason(),baling.getRepairRecord(),baling.getRemark(),baling.getCreateTime(),baling.getCreateOperator(),baling.getUseNum(),1);
    }
    public int subAccessories(Baling baling){
        String sql = "update yb_accessories_table set storage_number = storage_number - ? where accessories_name = ?";
        return jdbcTemplate.update(sql,baling.getUseNum(),baling.getRepairRecord());
    }
    public int addAccessories(Baling baling){
        String sql = "insert into yb_accessories_table (accessories_name, storage_number, create_time, create_operator,complete) values (?,?,?,?,?)";
        return jdbcTemplate.update(sql,baling.getRepairRecord(),-baling.getUseNum(),baling.getCreateTime(),baling.getCreateOperator(),1);
    }
    public Map<String,Object> selectRepairRecordList(Baling baling,Integer offset){
        StringBuilder sql = new StringBuilder("select * from yb_repair_view where complete = 1");
        StringBuilder countSql = new StringBuilder("select count(*) from yb_repair_view where complete = 1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();
        if(baling.getDeviceNo() != null){
            sql.append(" and device_no = ?");
            countSql.append(" and device_no = ?");
            params.add(baling.getDeviceNo());
            countParams.add(baling.getDeviceNo());
        }
        sql.append(" order by create_time desc limit ?,?");
        params.add(offset);
        params.add(baling.getPageSize());
        List<Baling> data =  jdbcTemplate.query(sql.toString(),params.toArray(),(rs, rowNum)->{
            Baling b = new Baling();
            b.setYbRepairId(rs.getInt("yb_repair_id"));
            b.setDeviceNo(rs.getInt("device_no"));
            b.setOperator(rs.getString("operator"));
            b.setBadReason(rs.getString("bad_reason"));
            b.setRepairRecord(rs.getString("repair_record"));
            b.setRemark(rs.getString("remark"));
            b.setCreateTime(rs.getString("create_time"));
            b.setUseNum(rs.getInt("use_num"));
            b.setCreateOperator(rs.getString("create_operator"));
            return b;
        });
        int total = jdbcTemplate.queryForObject(countSql.toString(),countParams.toArray(),Integer.class);
        Map<String,Object> result = new HashMap<>();
        result.put("data",data);
        result.put("total",total);
        return result;
    }

    public int addAccessoriesStorage(Baling baling){
        String sql = "update yb_accessories_table set storage_number = storage_number + ? where accessories_name = ?";
        return jdbcTemplate.update(sql,baling.getUseNum(),baling.getAccessoriesName());
    }

    public int addAccessoriesType(Baling baling){
        String sql = "insert into yb_accessories_table (accessories_name, storage_number, remark, create_time, create_operator,complete) values (?,?,?,?,?,?)";
        return jdbcTemplate.update(sql,baling.getAccessoriesName(),baling.getStorageNumber(),baling.getRemark(),baling.getCreateTime(),baling.getCreateOperator(),1);
    }

    public int editDevice(Baling baling){
        String sql = "update yb_device_table set device_no = ?, cylinder_spec = ?, operator = ?, remark = ? where yb_device_id = ?";
        return jdbcTemplate.update(sql,baling.getDeviceNo(),baling.getCylinderSpec(),baling.getOperator(),baling.getRemark(),baling.getYbDeviceId());
    }
    public int updateRepairRecord(Baling baling){
        String sql = "update yb_repair_table set device_no = ?, bad_reason = ?, repair_record = ?, remark = ? ,use_num = ? ,create_time = ? where yb_repair_id = ?";
        return jdbcTemplate.update(sql,baling.getDeviceNo(),baling.getBadReason(),baling.getNewRecord(),baling.getRemark(),baling.getNewNum(),baling.getCreateTime(),baling.getYbRepairId());
    }
    public int updateAccessories(Baling baling){
        String sql = "update yb_accessories_table set storage_number = storage_number + ? where accessories_name = ?";
        return jdbcTemplate.update(sql,(baling.getUseNum()-baling.getNewNum()),baling.getRepairRecord());
    }
    public int updateAccessories2(Baling baling){
        String sql = "update yb_accessories_table set storage_number = storage_number + ? where accessories_name = ?";
        jdbcTemplate.update(sql,baling.getUseNum(),baling.getRepairRecord());
        return jdbcTemplate.update(sql,-(baling.getNewNum()),baling.getNewRecord());
    }
    public int updateAccessoriesStorage(Baling baling){
        String sql = "update yb_accessories_table set accessories_name = ?,storage_number = ? , threshold = ? , remark = ?" +
                " where yb_accessories_id = ?";
        return jdbcTemplate.update(sql,baling.getAccessoriesName(),baling.getStorageNumber(),baling.getThreshold(),baling.getRemark(),baling.getAccessoriesId());
    }
    public int[] batchAddMachine(List<Baling> balingList){
        String sql = "insert into yb_device_table (device_no, cylinder_spec, operator, brand, is_safety, remark, create_time, create_operator,complete) " +
                "values (?,?,?,?,?,?,?,?,?)";
        List<Object[]> params = new ArrayList<>();
        for (Baling baling : balingList) {
            params.add(new Object[]{baling.getDeviceNo(),baling.getCylinderSpec(),baling.getOperator(),baling.getBrand(),baling.getIsSafety(),baling.getRemark(),baling.getCreateTime(),baling.getCreateOperator(),1});
        }
        return jdbcTemplate.batchUpdate(sql,params);
    }

}
