package org.example.repository;

import org.example.DTO.FabricFlowQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.*;

@Repository
public class FabricFlowRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public Map<String, Object> query(FabricFlowQuery query) {
        if (query == null || query.pageNum < 1 || query.pageSize < 1 || query.pageSize > 1000
                || (query.snapshotId != null && query.snapshotId < 0)) {
            throw new IllegalArgumentException("分页参数无效，每页最多1000条");
        }
        StringBuilder where = new StringBuilder(" WHERE l.fabric_flow_id <= ?");
        List<Object> filters = new ArrayList<>();
        if (!blank(query.fabricCode)) { where.append(" AND l.fabric_code = ?"); filters.add(query.fabricCode.trim()); }
        if (!blank(query.fabricName)) { where.append(" AND f.fabric_name LIKE ?"); filters.add("%" + query.fabricName.trim() + "%"); }
        if (!blank(query.storageCode)) {
            where.append(" AND (l.storage_code = ? OR l.old_storage_code = ? OR l.new_storage_code = ?)");
            for (int i = 0; i < 3; i++) filters.add(query.storageCode.trim());
        }
        if (!blank(query.operator)) { where.append(" AND l.create_operator LIKE ?"); filters.add("%" + query.operator.trim() + "%"); }
        if (!blank(query.type)) {
            if ("unmarked".equals(query.type)) where.append(" AND (l.`type` IS NULL OR TRIM(l.`type`) = '')");
            else if (Arrays.asList("stocktake", "create", "delist", "shelving", "update", "transfer").contains(query.type)) { where.append(" AND l.`type` = ?"); filters.add(query.type); }
            else if ("other".equals(query.type)) where.append(" AND l.`type` IS NOT NULL AND TRIM(l.`type`) <> '' AND l.`type` NOT IN ('stocktake','create','delist','shelving','update','transfer')");
            else throw new IllegalArgumentException("无效的流水类型");
        }
        if (!blank(query.startDate) || !blank(query.endDate)) {
            try {
                LocalDate start = LocalDate.parse(query.startDate);
                LocalDate end = LocalDate.parse(query.endDate);
                if (start.isAfter(end) || start.getYear() < 1000 || end.getYear() > 9998) throw new IllegalArgumentException();
                where.append(" AND l.create_time >= ? AND l.create_time < ?");
                filters.add(Timestamp.valueOf(start.atStartOfDay()));
                filters.add(Timestamp.valueOf(end.plusDays(1).atStartOfDay()));
            } catch (Exception e) { throw new IllegalArgumentException("请选择有效的开始和结束日期"); }
        }
        Long snapshot = query.snapshotId == null
                ? jdbcTemplate.queryForObject("SELECT COALESCE(MAX(fabric_flow_id),0) FROM fabric_flow_table", Long.class)
                : query.snapshotId;
        List<Object> params = new ArrayList<>();
        params.add(snapshot); params.addAll(filters);
        // 档案停用/删除后仍保留流水；重复编码也不放大流水条数。
        String from = " FROM fabric_flow_table l LEFT JOIN fabric_table f ON f.fabric_id = " +
                "(SELECT MIN(d.fabric_id) FROM fabric_table d WHERE d.fabric_code = l.fabric_code)" + where;
        Long total = jdbcTemplate.queryForObject("SELECT COUNT(*)" + from, params.toArray(), Long.class);
        params.add((long) (query.pageNum - 1) * query.pageSize);
        params.add(query.pageSize);
        List<Map<String, Object>> rows = jdbcTemplate.query("SELECT l.*, f.fabric_name, f.fabric_color, f.fabric_spec, " +
                "f.fabric_width, f.vat_no, f.fabric_unit, DATE_FORMAT(l.create_time,'%Y-%m-%d %H:%i:%s') flow_time" +
                from + " ORDER BY l.create_time DESC, l.fabric_flow_id DESC LIMIT ?,?", params.toArray(), (rs, n) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", rs.getLong("fabric_flow_id"));
            row.put("fabricCode", rs.getString("fabric_code"));
            row.put("fabricName", rs.getString("fabric_name"));
            row.put("fabricColor", rs.getString("fabric_color"));
            row.put("fabricSpec", rs.getString("fabric_spec"));
            row.put("fabricWidth", rs.getString("fabric_width"));
            row.put("vatNo", rs.getString("vat_no"));
            row.put("fabricUnit", rs.getString("fabric_unit"));
            row.put("operatorWeight", rs.getBigDecimal("operator_weight"));
            row.put("storageCode", rs.getString("storage_code"));
            row.put("oldStorageCode", rs.getString("old_storage_code"));
            row.put("newStorageCode", rs.getString("new_storage_code"));
            row.put("type", rs.getString("type"));
            row.put("createOperator", rs.getString("create_operator"));
            row.put("createTime", rs.getString("flow_time"));
            return row;
        });
        Map<String, Object> result = new HashMap<>();
        result.put("data", rows); result.put("total", total); result.put("snapshotId", snapshot);
        return result;
    }

    private boolean blank(String value) { return value == null || value.trim().isEmpty(); }
}
