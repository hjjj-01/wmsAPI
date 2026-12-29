package org.example.service;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ApprovalLabelService {
    private static final String ACCESSORY = "accessoryNameChange";
    private static final String FABRIC = "fabricInfoChange";
    private static final String ACCESSORY_LABELS =
            "SELECT a.id,m.fl_code AS flCode,m.fl_all_name AS flAllName " +
            "FROM fl_accessory_name_change a JOIN fl_detail_table m ON m.fl_id=a.fl_id AND m.fl_code=a.fl_code " +
            "WHERE a.id IN (:ids) AND a.status='APPROVED' AND m.complete=1 " +
            "AND (BINARY m.fl_name <=> BINARY a.new_name) AND (BINARY m.fl_color <=> BINARY a.new_color) " +
            "AND (BINARY m.fl_type <=> BINARY a.new_spec) AND (BINARY m.fl_all_name <=> BINARY a.new_full_name)";
    private static final String FABRIC_LABELS =
            "SELECT a.id,m.fabric_code AS fabricCode,m.fabric_name AS fabricName," +
            "m.fabric_color AS fabricColor,m.fabric_width AS fabricWidth " +
            "FROM fl_fabric_info_change a JOIN fabric_table m ON m.fabric_id=a.fabric_id AND m.fabric_code=a.fabric_code " +
            "WHERE a.id IN (:ids) AND a.status='APPROVED' AND m.complete=1 " +
            "AND (BINARY m.fabric_name <=> BINARY a.new_name) AND (BINARY m.fabric_color <=> BINARY a.new_color) " +
            "AND (BINARY m.fabric_width <=> BINARY a.new_width)";

    private final NamedParameterJdbcTemplate jdbc;
    private final PermissionService permissions;

    public ApprovalLabelService(NamedParameterJdbcTemplate jdbc, PermissionService permissions) {
        this.jdbc = jdbc;
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> labels(String module, List<Long> requested) {
        boolean fabric = isFabric(module);
        List<Long> ids = ids(requested);
        Map<Long, Map<String, Object>> rows = jdbc.queryForList(fabric ? FABRIC_LABELS : ACCESSORY_LABELS,
                        new MapSqlParameterSource("ids", ids)).stream()
                .collect(Collectors.toMap(row -> ((Number) row.get("id")).longValue(), Function.identity()));
        if (rows.size() != ids.size()) {
            throw new IllegalArgumentException("所选申请包含尚未通过或档案已变更的记录，请核对后重试");
        }
        String key = fabric ? "fabricCode" : "flCode";
        Map<Object, Map<String, Object>> labels = new LinkedHashMap<>();
        for (Long id : ids) {
            Map<String, Object> row = rows.get(id);
            row.remove("id");
            labels.putIfAbsent(row.get(key), row);
        }
        return new ArrayList<>(labels.values());
    }

    @Transactional
    public void markPrinted(String module, List<Long> requested, String account) {
        String table = isFabric(module) ? "fl_fabric_info_change" : "fl_accessory_name_change";
        List<Long> ids = ids(requested);
        MapSqlParameterSource params = new MapSqlParameterSource("ids", ids);
        List<Long> approved = jdbc.queryForList("SELECT id FROM " + table +
                " WHERE id IN (:ids) AND status='APPROVED' ORDER BY id FOR UPDATE", params, Long.class);
        if (approved.size() != ids.size()) throw new IllegalArgumentException("只能登记已通过的申请");
        params.addValue("account", account).addValue("name", permissions.findDisplayNameByUsername(account));
        jdbc.update("UPDATE " + table + " SET printed_at=NOW(),printed_by=:name,printed_account=:account " +
                "WHERE id IN (:ids) AND status='APPROVED'", params);
    }

    private boolean isFabric(String module) {
        if (FABRIC.equals(module)) return true;
        if (ACCESSORY.equals(module)) return false;
        throw new IllegalArgumentException("审批类型无效");
    }

    private List<Long> ids(List<Long> requested) {
        if (requested == null || requested.isEmpty() || requested.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("请选择有效审批记录");
        }
        return new ArrayList<>(new LinkedHashSet<>(requested));
    }
}
