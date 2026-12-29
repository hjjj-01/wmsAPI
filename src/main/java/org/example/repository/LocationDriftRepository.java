package org.example.repository;

import org.example.DTO.LocationDriftRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.*;

@Repository
public class LocationDriftRepository {
    private final JdbcTemplate jdbc;
    private final AccessoriesRepository accessories;

    public LocationDriftRepository(JdbcTemplate jdbc, AccessoriesRepository accessories) {
        this.jdbc = jdbc;
        this.accessories = accessories;
    }

    public static class Material {
        public String flCode;
        public String flAllName;
        public String flUnit;
        public BigDecimal expectedNumber;
        public String status;
    }

    private static final RowMapper<Material> MATERIAL_MAPPER = (rs, rowNum) -> {
        Material item = new Material();
        item.flCode = rs.getString("fl_code");
        item.flAllName = rs.getString("fl_all_name");
        item.flUnit = rs.getString("fl_unit");
        item.expectedNumber = rs.getBigDecimal("expected_number");
        return item;
    };

    public String findStorage(String code, boolean lock) {
        // 历史档案中存在同编码的多条库位记录，统一选取最早的有效主键。
        List<Integer> ids = jdbc.queryForList("SELECT fl_storage_id FROM fl_storage_table " +
                "WHERE storage_code = ? AND complete = 1 ORDER BY fl_storage_id LIMIT 1", Integer.class, code);
        if (ids.isEmpty()) return null;
        List<String> locations = jdbc.queryForList("SELECT storage_code FROM fl_storage_table " +
                "WHERE fl_storage_id = ? AND complete = 1 AND storage_code = ?" + (lock ? " FOR UPDATE" : ""),
                String.class, ids.get(0), code);
        return locations.isEmpty() ? null : locations.get(0);
    }

    public List<Material> inventory(String storageCode) {
        String sql = "SELECT d.fl_code, " +
                "COALESCE(d.fl_all_name, '') AS fl_all_name, COALESCE(d.fl_unit, '') AS fl_unit, " +
                "SUM(i.storage_number) AS expected_number " +
                "FROM fl_inventory_table i JOIN fl_detail_table d ON d.fl_code = i.fl_code AND d.complete = 1 " +
                "WHERE i.storage_code = ? AND i.complete = 1 AND i.storage_number > 0 " +
                "AND i.fl_code IS NOT NULL AND TRIM(i.fl_code) <> '' " +
                "GROUP BY d.fl_code, d.fl_all_name, d.fl_unit ORDER BY d.fl_code";
        return jdbc.query(sql, MATERIAL_MAPPER, storageCode);
    }

    public Material material(String code) {
        List<Material> rows = jdbc.query("SELECT fl_code, COALESCE(fl_all_name, '') AS fl_all_name, " +
                "COALESCE(fl_unit, '') AS fl_unit, 0 AS expected_number " +
                "FROM fl_detail_table WHERE fl_code = ? AND complete = 1", MATERIAL_MAPPER, code);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public Map<String, Object> previousChecks(String storageCode) {
        return jdbc.queryForMap("SELECT COUNT(DISTINCT batch_id) AS previousCount, " +
                "DATE_FORMAT(MAX(check_time), '%Y-%m-%d %H:%i:%s') AS lastCheckTime " +
                "FROM fl_location_drift_check WHERE storage_code = ?", storageCode);
    }

    public List<Map<String, Object>> batch(String batchId) {
        return jdbc.queryForList("SELECT storage_code, operator_account, fl_code, check_status " +
                "FROM fl_location_drift_check WHERE batch_id = ?", batchId);
    }

    public void save(String batchId, String storageCode, String account, String operator, List<Material> items) {
        List<String> codes = new ArrayList<>();
        for (Material item : items) {
            if (!item.flCode.isEmpty()) codes.add(item.flCode);
        }
        accessories.requireActiveAccessories(codes);
        Timestamp time = jdbc.queryForObject("SELECT CURRENT_TIMESTAMP", Timestamp.class);
        List<Object[]> params = new ArrayList<>();
        for (Material item : items) {
            params.add(new Object[]{batchId, storageCode, item.flCode, item.flAllName,
                    item.expectedNumber, item.flUnit, item.status, account, operator, time});
        }
        int[] inserted = jdbc.batchUpdate("INSERT INTO fl_location_drift_check " +
                "(batch_id, storage_code, fl_code, fl_all_name, expected_number, fl_unit, check_status, " +
                "operator_account, operator_name, check_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", params);
        if (inserted.length != items.size()) throw new IllegalStateException("核验结果保存失败");
        for (int count : inserted) {
            if (count != 1 && count != java.sql.Statement.SUCCESS_NO_INFO) {
                throw new IllegalStateException("核验结果保存失败");
            }
        }
    }

    private String filters(LocationDriftRequest request, LocalDate start, LocalDate end, List<Object> args) {
        StringBuilder where = new StringBuilder(" FROM fl_location_drift_check WHERE 1=1");
        String[] columns = {"storage_code", "fl_code", "fl_all_name", "operator_name"};
        String[] values = {request.storageCode, request.flCode, request.flAllName, request.operatorName};
        for (int i = 0; i < columns.length; i++) {
            if (values[i] != null && !values[i].trim().isEmpty()) {
                where.append(" AND ").append(columns[i]).append(" LIKE CONCAT('%', ?, '%')");
                args.add(values[i].trim());
            }
        }
        if (request.status != null && !request.status.isEmpty()) {
            where.append(" AND check_status = ?");
            args.add(request.status);
        }
        if (request.batchId != null && !request.batchId.isEmpty()) {
            where.append(" AND batch_id = ?");
            args.add(request.batchId);
        }
        if (start != null) {
            where.append(" AND check_time >= ?");
            args.add(Timestamp.valueOf(start.atStartOfDay()));
        }
        if (end != null) {
            where.append(" AND check_time < ?");
            args.add(Timestamp.valueOf(end.plusDays(1).atStartOfDay()));
        }
        return where.toString();
    }

    private static final String RECORD_COLUMNS = "SELECT id, batch_id AS batchId, " +
            "storage_code AS storageCode, fl_code AS flCode, fl_all_name AS flAllName, " +
            "expected_number AS expectedNumber, fl_unit AS flUnit, check_status AS status, " +
            "operator_name AS operatorName, DATE_FORMAT(check_time, '%Y-%m-%d %H:%i:%s') AS checkTime";
    private static final String RECORD_ORDER = " ORDER BY check_time DESC, id DESC";

    public Map<String, Object> list(LocationDriftRequest request, LocalDate start, LocalDate end) {
        List<Object> args = new ArrayList<>();
        String where = filters(request, start, end, args);
        Map<String, Object> summary = jdbc.queryForMap("SELECT COUNT(*) AS total, " +
                "COUNT(DISTINCT batch_id) AS batches, COUNT(DISTINCT storage_code) AS locations, " +
                "COALESCE(SUM(check_status = 'MISSING'), 0) AS missing, " +
                "COALESCE(SUM(check_status = 'EXTRA'), 0) AS extra" + where, args.toArray());
        int page = Math.max(1, request.pageNum == null ? 1 : request.pageNum);
        int size = Math.min(200, Math.max(1, request.pageSize == null ? 20 : request.pageSize));
        args.add((long) (page - 1) * size);
        args.add(size);
        List<Map<String, Object>> rows = jdbc.queryForList(RECORD_COLUMNS + where + RECORD_ORDER + " LIMIT ?, ?", args.toArray());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("data", rows);
        result.put("total", summary.get("total"));
        result.put("summary", summary);
        return result;
    }

    public List<Map<String, Object>> exportRecords(LocationDriftRequest request, LocalDate start, LocalDate end) {
        List<Object> args = new ArrayList<>();
        String where = filters(request, start, end, args);
        return jdbc.queryForList(RECORD_COLUMNS + where + RECORD_ORDER, args.toArray());
    }
}
