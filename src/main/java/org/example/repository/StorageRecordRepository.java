package org.example.repository;

import org.example.model.Storage;
import org.example.model.StorageRecord;
import org.example.service.BatchNoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StorageRecordRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private BatchNoService batchNoService;

    public int storageRegister(StorageRecord storageRecord){
        String sql = "insert into storage_record_table set order_no = ?,storage = ?,person = ?,create_time = ?,complete=?,box_num = ?";
        return jdbcTemplate.update(sql,storageRecord.getOrderNo(),storageRecord.getStorage(),storageRecord.getPerson(),storageRecord.getCreateTime(),1,storageRecord.getBoxNum());
    }
    public List<StorageRecord> searchOrder(StorageRecord storageRecord){
        String sql = "select * from storage_record_table where order_no like concat('%', ?, '%') and complete = ?";
        return jdbcTemplate.query(sql,new Object[]{storageRecord.getOrderNo(),1},(rs, rowNum) -> {
            StorageRecord s = new StorageRecord();
            s.setStorageRecordId(rs.getInt("storage_record_id"));
            s.setOrderNo(rs.getString("order_no"));
            s.setStorage(rs.getString("storage"));
            s.setPerson(rs.getString("person"));
            s.setCreateTime(rs.getString("create_time"));
            s.setBoxNum(rs.getInt("box_num"));
            return s;
        });
    }
    public int transfer(StorageRecord storageRecord){
        String sql = "update storage_record_table set storage = ?,person = ?,create_Time = ? where storage_record_id = ?";
        return jdbcTemplate.update(sql,storageRecord.getStorage(),storageRecord.getPerson(),storageRecord.getCreateTime(),storageRecord.getStorageRecordId());
    }
    public Map<String,Object> searchRecordList(StorageRecord storageRecord, Integer offset){
        StringBuilder batchSql = new StringBuilder("select * from storage_record_table where complete = 1");
        StringBuilder countSql = new StringBuilder("select count(*) from storage_record_table where complete = 1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();
        if(storageRecord.getOrderNos() != null && !storageRecord.getOrderNos().isEmpty()){
            batchSql.append(" and order_no in (");
            for(int i = 0; i < storageRecord.getOrderNos().size(); i++){
                batchSql.append("?");
                if(i != storageRecord.getOrderNos().size() - 1){
                    batchSql.append(",");
                }
            }
            batchSql.append(")");
            countSql.append(" and order_no in (");
            for(int i = 0; i < storageRecord.getOrderNos().size(); i++) {
                countSql.append("?");
                if (i != storageRecord.getOrderNos().size() - 1) {
                    countSql.append(",");
                }
            }
            countSql.append(")");
            params.addAll(storageRecord.getOrderNos());
            countParams.addAll(storageRecord.getOrderNos());
        }

        batchSql.append(" limit ?,?");
        params.add(offset);
        params.add(storageRecord.getPageSize());

        Map<String,Object> result = new HashMap<>();
        List<StorageRecord> data = jdbcTemplate.query(batchSql.toString(),params.toArray(),(rs, rowNum) -> {
            StorageRecord s = new StorageRecord();
            s.setStorageRecordId(rs.getInt("storage_record_id"));
            s.setOrderNo(rs.getString("order_no"));
            s.setStorage(rs.getString("storage"));
            s.setPerson(rs.getString("person"));
            s.setCreateTime(rs.getString("create_time"));
            s.setBoxNum(rs.getInt("box_num"));
            return s;
        });
        int count = jdbcTemplate.queryForObject(countSql.toString(),countParams.toArray(),Integer.class);
        result.put("data",data);
        result.put("count",count);
        return result;
    }

    public boolean storageRecordSave(StorageRecord storageRecord){
        String sql = "insert into storage_record_table set order_no = ?,storage = ?,person = ?,create_time = ?,image_path = ?,picking_no = ?,link = ?" +
                ",pallet_count = ? , box_count = ?,work_no = ? , is_complete = ?";
        return jdbcTemplate.update(sql,storageRecord.getOrderNo(),storageRecord.getStorage(),storageRecord.getPerson(),storageRecord.getCreateTime(),
                storageRecord.getImagePath(),storageRecord.getPickingNo(),storageRecord.getLink(),storageRecord.getPalletCount(),storageRecord.getBoxCount()
                ,storageRecord.getWorkNo(),storageRecord.getIsComplete()) > 0;
    }

    public List<StorageRecord> storageRecordList(StorageRecord storageRecord,Integer offset){
        StringBuilder sql = new StringBuilder("select * from storage_record_table where 1=1");
        List<Object> params = new ArrayList<>();
        if(storageRecord.getOrderNos() != null && !storageRecord.getOrderNos().isEmpty()){
            sql.append(" and order_no in (");
            appendPlaceholders(sql, storageRecord.getOrderNos().size());
            sql.append(")");
            params.addAll(storageRecord.getOrderNos());
        } else if(storageRecord.getOrderNo() != null && !storageRecord.getOrderNo().isEmpty()){
            sql.append(" and order_no like concat('%', ?, '%')");
            params.add(storageRecord.getOrderNo());
        }
        if(storageRecord.getPickingNos() != null && !storageRecord.getPickingNos().isEmpty()){
            sql.append(" and picking_no in (");
            appendPlaceholders(sql, storageRecord.getPickingNos().size());
            sql.append(")");
            params.addAll(storageRecord.getPickingNos());
        } else if(storageRecord.getPickingNo() != null && !storageRecord.getPickingNo().isEmpty()){
            sql.append(" and picking_no like concat('%', ?, '%')");
            params.add(storageRecord.getPickingNo());
        }

        sql.append(" order by create_time desc");

        return jdbcTemplate.query(sql.toString(),params.toArray(),(rs, rowNum) -> {
            StorageRecord s = new StorageRecord();
            s.setStorageRecordId(rs.getInt("storage_record_id"));
            s.setOrderNo(rs.getString("order_no"));
            s.setStorage(rs.getString("storage"));
            s.setLink(rs.getString("link"));
            s.setPerson(rs.getString("person"));
            s.setCreateTime(rs.getString("create_time"));
            s.setImagePath(rs.getString("image_path"));
            s.setPickingNo(rs.getString("picking_no"));
            s.setPalletCount(rs.getInt("pallet_count"));
            s.setBoxCount(rs.getInt("box_count"));
            s.setIsComplete(rs.getInt("is_complete"));
            s.setWorkNo(rs.getString("work_no"));
            return s;
        });
    }

    private void appendPlaceholders(StringBuilder sql, int count) {
        for (int i = 0; i < count; i++) {
            if (i > 0) sql.append(",");
            sql.append("?");
        }
    }

    @Transactional
    public boolean storageMoveSave(StorageRecord storageRecord){
        String subSql = "update storage_record_table set box_count =  box_count - ?,pallet_count = pallet_count - ? ,update_time = ? where storage_record_id = ?";
        String addSql = "insert into storage_record_table set order_no = ?,storage = ?,person = ?,create_time = ?,link = ?" +
                ",pallet_count = ? , box_count = ?";
        jdbcTemplate.update(subSql,storageRecord.getBoxCount(),storageRecord.getPalletCount(),storageRecord.getUpdateTime(),storageRecord.getStorageRecordId());
        return jdbcTemplate.update(addSql,storageRecord.getOrderNo(),storageRecord.getTargetStorage(),storageRecord.getPerson(),storageRecord.getUpdateTime(), storageRecord.getLink(),storageRecord.getPalletCount(),storageRecord.getBoxCount()) > 0;
    }
}
