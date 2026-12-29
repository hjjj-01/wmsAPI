package org.example.repository;

import org.example.model.Accessories;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.test.util.ReflectionTestUtils;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccessoryStocktakeTimeQueryTest {
    @Test
    @SuppressWarnings("unchecked")
    void returnsTimeAndUsesSameInclusiveDateFilterForListCountAndExport() throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Accessories filter = new Accessories();
        filter.setStocktakeStartDate("2026-11-15");
        filter.setStocktakeEndDate("2026-11-15");
        Object[] bounds = {Timestamp.valueOf("2026-11-15 00:00:00"), Timestamp.valueOf("2026-11-16 00:00:00")};
        ResultSet rs = mock(ResultSet.class);
        when(rs.getString("inventory_stocktake_time")).thenReturn("2026-11-15 12:30:00");
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenAnswer(call -> {
            String sql = call.getArgument(0);
            assertTrue(sql.contains("and exists (select 1 from fl_detail_table d_active"));
            assertTrue(sql.contains("d_active.complete = 1"));
            assertTrue(sql.contains("date_format(i.stocktake_time, '%Y-%m-%d %H:%i:%s')"));
            assertTrue(sql.contains("i.stocktake_time >= ? AND i.stocktake_time < ?"));
            Object[] params = call.getArgument(1);
            assertArrayEquals(bounds, java.util.Arrays.copyOf(params, 2));
            assertEquals(0, params[2]);
            RowMapper<Accessories> mapper = call.getArgument(2);
            return Collections.singletonList(mapper.mapRow(rs, 0));
        });
        when(jdbc.queryForObject(anyString(), any(Object[].class), eq(Integer.class))).thenAnswer(call -> {
            assertTrue(((String) call.getArgument(0)).contains("i.stocktake_time >= ? AND i.stocktake_time < ?"));
            assertArrayEquals(bounds, call.getArgument(1));
            return 1;
        });
        for (int pageSize : new int[]{200, 99999}) {
            Map<String,Object> result = repository.searchFlInventoryData(filter, 0, pageSize);
            assertEquals("2026-11-15 12:30:00", ((List<Accessories>)result.get("data")).get(0).getStocktakeTime());
            assertEquals(1, result.get("total"));
        }
    }

    @Test
    void rejectsIncompleteAndReversedRanges() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Accessories filter = new Accessories();
        filter.setStocktakeStartDate("2026-11-15");
        assertThrows(IllegalArgumentException.class, () -> repository.searchFlInventoryData(filter, 0, 200));
        filter.setStocktakeEndDate("2026-11-14");
        assertThrows(IllegalArgumentException.class, () -> repository.searchFlInventoryData(filter, 0, 200));
        verifyNoInteractions(jdbc);
    }
}
