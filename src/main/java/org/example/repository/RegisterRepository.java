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
        syncRegisterSetRecordTable();
        String sql = "insert into register_set_record set submitter = ?,factory_code = ?,remark = ?,image_path = ?,check_no = ?,create_time = now()";
        return jdbcTemplate.update(sql,
                registerSetRecord.getSubmitter(),
                registerSetRecord.getFactoryCode(),
                registerSetRecord.getRemark(),
                registerSetRecord.getImagePath(),
                registerSetRecord.getCheckNo());
    }

    public Map<String, Object> searchRegisterSetRecordList(RegisterSetRecord registerSetRecord, int offset) {
        syncRegisterSetRecordTable();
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

    private void syncRegisterSetRecordTable() {
        String sql = "create table if not exists register_set_record ("
                + "id int primary key auto_increment,"
                + "submitter varchar(100),"
                + "factory_code varchar(100),"
                + "remark text,"
                + "image_path text,"
                + "check_no varchar(255),"
                + "create_time datetime default current_timestamp,"
                + "index idx_submitter (submitter),"
                + "index idx_factory_code (factory_code),"
                + "index idx_check_no (check_no),"
                + "index idx_create_time (create_time)"
                + ") engine=InnoDB default charset=utf8mb4";
        jdbcTemplate.execute(sql);
        addColumnIfMissing("submitter", "alter table register_set_record add column submitter varchar(100)");
        addColumnIfMissing("factory_code", "alter table register_set_record add column factory_code varchar(100)");
        dropColumnIfExists("program_list");
        dropColumnIfExists("program_code");
    }

    private void addColumnIfMissing(String columnName, String alterSql) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.columns where table_schema = database() and table_name = 'register_set_record' and column_name = ?",
                new Object[]{columnName},
                Integer.class);
        if (count == null || count == 0) {
            jdbcTemplate.execute(alterSql);
        }
    }

    private void dropColumnIfExists(String columnName) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.columns where table_schema = database() and table_name = 'register_set_record' and column_name = ?",
                new Object[]{columnName},
                Integer.class);
        if (count != null && count > 0) {
            jdbcTemplate.execute("alter table register_set_record drop column " + columnName);
        }
    }
}
