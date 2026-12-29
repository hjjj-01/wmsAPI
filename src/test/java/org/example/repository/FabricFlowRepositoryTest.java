package org.example.repository;

import org.example.DTO.FabricFlowQuery;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.test.util.ReflectionTestUtils;
import java.sql.Timestamp;
import java.sql.ResultSet;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FabricFlowRepositoryTest {
    @Test
    void newTypesAreFilterableAndExcludedFromOther() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        FabricFlowRepository repository = new FabricFlowRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        for (String type : Arrays.asList("create", "delist", "shelving", "update", "transfer", "other")) {
            FabricFlowQuery query = new FabricFlowQuery();
            query.snapshotId = 123L; query.type = type;
            when(jdbc.queryForObject(anyString(), any(Object[].class), eq(Long.class))).thenAnswer(call -> {
                String sql = call.getArgument(0);
                if ("other".equals(type)) {
                    assertTrue(sql.contains("NOT IN ('stocktake','create','delist','shelving','update','transfer')"));
                    assertArrayEquals(new Object[]{123L}, call.getArgument(1));
                } else {
                    assertTrue(sql.contains("l.`type` = ?"));
                    assertArrayEquals(new Object[]{123L, type}, call.getArgument(1));
                }
                return 0L;
            });
            repository.query(query);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtersCountAndRowsEquallyAndPreservesHistoricalFlowValues() throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        FabricFlowRepository repository = new FabricFlowRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        FabricFlowQuery query = new FabricFlowQuery();
        query.snapshotId = 6000L; query.fabricCode = " FA001 "; query.fabricName = "棉";
        query.storageCode = "R01"; query.operator = "张"; query.type = "stocktake";
        query.startDate = "2026-11-15"; query.endDate = "2026-11-15";
        query.pageNum = 2; query.pageSize = 50;
        Object[] expected = {6000L, "FA001", "%棉%", "R01", "R01", "R01", "%张%", "stocktake",
                Timestamp.valueOf("2026-11-15 00:00:00"), Timestamp.valueOf("2026-11-16 00:00:00")};
        final String[] countSql = new String[1];
        when(jdbc.queryForObject(anyString(), any(Object[].class), eq(Long.class))).thenAnswer(call -> {
            countSql[0] = call.getArgument(0);
            assertArrayEquals(expected, call.getArgument(1));
            assertTrue(countSql[0].contains("LEFT JOIN fabric_table"));
            assertFalse(countSql[0].contains("complete = 1"));
            return 51L;
        });
        ResultSet rs = mock(ResultSet.class);
        when(rs.getBigDecimal("operator_weight")).thenReturn(new BigDecimal("-2.5"));
        when(rs.getString("type")).thenReturn("stocktake");
        when(rs.getString("old_storage_code")).thenReturn("R01");
        when(rs.getString("flow_time")).thenReturn("2026-11-15 12:30:00");
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenAnswer(call -> {
            String sql = call.getArgument(0);
            assertTrue(sql.contains(countSql[0].substring("SELECT COUNT(*)".length())));
            assertTrue(sql.endsWith("ORDER BY l.create_time DESC, l.fabric_flow_id DESC LIMIT ?,?"));
            Object[] params = call.getArgument(1);
            assertArrayEquals(expected, Arrays.copyOf(params, expected.length));
            assertEquals(50L, params[expected.length]);
            assertEquals(50, params[expected.length + 1]);
            RowMapper<Map<String,Object>> mapper = call.getArgument(2);
            return Collections.singletonList(mapper.mapRow(rs, 0));
        });
        Map<String,Object> result = repository.query(query);
        Map<String,Object> row = ((List<Map<String,Object>>)result.get("data")).get(0);
        assertEquals(new BigDecimal("-2.5"), row.get("operatorWeight"));
        assertNull(row.get("fabricName"));
        assertEquals("stocktake", row.get("type"));
        assertEquals(6000L, result.get("snapshotId"));
        assertEquals(51L, result.get("total"));
    }

    @Test
    void rejectsInvalidFiltersBeforeDatabaseRead() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        FabricFlowRepository repository = new FabricFlowRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        FabricFlowQuery query = new FabricFlowQuery();
        query.pageSize = 1001;
        assertThrows(IllegalArgumentException.class, () -> repository.query(query));
        query.pageSize = 50; query.type = "forged";
        assertThrows(IllegalArgumentException.class, () -> repository.query(query));
        query.type = ""; query.startDate = "2026-11-16"; query.endDate = "2026-11-15";
        assertThrows(IllegalArgumentException.class, () -> repository.query(query));
        verifyNoInteractions(jdbc);
    }

    @Test
    @SuppressWarnings("unchecked")
    void unmarkedTypeIncludesNullAndBlankAndNewQueriesCaptureSnapshot() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        FabricFlowRepository repository = new FabricFlowRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        FabricFlowQuery query = new FabricFlowQuery(); query.type = "unmarked";
        when(jdbc.queryForObject(anyString(), eq(Long.class))).thenReturn(123L);
        when(jdbc.queryForObject(anyString(), any(Object[].class), eq(Long.class))).thenAnswer(call -> {
            assertTrue(((String)call.getArgument(0)).contains("l.`type` IS NULL OR TRIM(l.`type`) = ''"));
            assertArrayEquals(new Object[]{123L}, call.getArgument(1));
            return 0L;
        });
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenReturn(Collections.emptyList());
        assertEquals(123L, repository.query(query).get("snapshotId"));
    }
}
