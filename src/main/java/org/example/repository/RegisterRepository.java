package org.example.repository;

import org.example.model.RegisterSetRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class RegisterRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public int registerSetRecord(RegisterSetRecord registerSetRecord) {
        String sql = "insert into register_set_record set submitter = ?,factory_code = ?,remark = ?,image_path = ?,check_no = ?,create_time = now()";
        return jdbcTemplate.update(sql,
                registerSetRecord.getSubmitter(),
                registerSetRecord.getFactoryCode(),
                registerSetRecord.getRemark(),
                registerSetRecord.getImagePath(),
                registerSetRecord.getCheckNo());
    }

    public Map<String, Object> searchRegisterSetRecordList(RegisterSetRecord registerSetRecord, int offset) {
        StringBuilder sql = new StringBuilder("select * from register_set_record_view where 1 = 1");
        StringBuilder countSql = new StringBuilder("select count(*) from register_set_record_view where 1 = 1");
        List<Object> params = new ArrayList<>();
        List<Object> countParams = new ArrayList<>();

        appendLike(sql, countSql, params, countParams, "check_no", registerSetRecord.getCheckNo());
        appendLike(sql, countSql, params, countParams, "submitter", registerSetRecord.getSubmitter());
        appendLike(sql, countSql, params, countParams, "factory_code", registerSetRecord.getFactoryCode());

        if (registerSetRecord.getStartTime() != null && !registerSetRecord.getStartTime().isEmpty()) {
            sql.append(" and create_time >= ?");
            countSql.append(" and create_time >= ?");
            params.add(registerSetRecord.getStartTime());
            countParams.add(registerSetRecord.getStartTime());
        }
        if (registerSetRecord.getEndTime() != null && !registerSetRecord.getEndTime().isEmpty()) {
            sql.append(" and create_time <= ?");
            countSql.append(" and create_time <= ?");
            params.add(registerSetRecord.getEndTime());
            countParams.add(registerSetRecord.getEndTime());
        }

        sql.append(" order by create_time desc limit ?,?");
        params.add(offset);
        params.add(registerSetRecord.getPageSize());

        List<RegisterSetRecord> data = jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> {
            RegisterSetRecord record = new RegisterSetRecord();
            record.setId(rs.getInt("id"));
            record.setSubmitter(rs.getString("submitter"));
            record.setFactoryCode(rs.getString("factory_code"));
            record.setRemark(rs.getString("remark"));
            record.setImagePath(rs.getString("image_path"));
            record.setCheckNo(rs.getString("check_no"));
            record.setCreateTime(rs.getString("create_time"));
            record.setShopName(rs.getString("shop_name"));
            return record;
        });
        Integer count = jdbcTemplate.queryForObject(countSql.toString(), countParams.toArray(), Integer.class);

        Map<String, Object> result = new HashMap<>();
        result.put("data", data);
        result.put("count", count == null ? 0 : count);
        return result;
    }

    private void appendLike(StringBuilder sql, StringBuilder countSql, List<Object> params, List<Object> countParams, String columnName, String value) {
        if (value != null && !value.isEmpty()) {
            sql.append(" and ").append(columnName).append(" like concat('%', ?, '%')");
            countSql.append(" and ").append(columnName).append(" like concat('%', ?, '%')");
            params.add(value);
            countParams.add(value);
        }
    }

}
