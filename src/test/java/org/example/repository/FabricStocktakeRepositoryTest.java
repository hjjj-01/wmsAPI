package org.example.repository;

import org.example.model.Accessories;
import org.example.model.Fabric;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.test.util.ReflectionTestUtils;
import java.sql.ResultSet;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FabricStocktakeRepositoryTest {
    @Test
    @SuppressWarnings("unchecked")
    void statusDropdownsApplyEquallyToListAndCount() {
        for (Boolean stocktake : new Boolean[]{null, true, false}) {
            for (Boolean production : new Boolean[]{null, true, false}) {
                JdbcTemplate jdbc = mock(JdbcTemplate.class);
                AccessoriesRepository repository = new AccessoriesRepository();
                ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
                Accessories filter = new Accessories();
                filter.setHasStocktake(stocktake);
                filter.setHasProductionDate(production);
                java.util.function.Consumer<String> check = sql -> {
                    String stocktakeExists = "EXISTS (SELECT 1 FROM fabric_table sf WHERE sf.fabric_code = v.fabric_code AND sf.stocktake_time IS NOT NULL)";
                    String productionExists = "EXISTS (SELECT 1 FROM fabric_table pf WHERE pf.fabric_code = v.fabric_code AND pf.instock_time IS NOT NULL)";
                    assertEquals(stocktake != null, sql.contains(stocktakeExists));
                    assertEquals(production != null, sql.contains(productionExists));
                    if (stocktake != null) assertTrue(sql.contains(" AND " + (stocktake ? "" : "NOT ") + stocktakeExists));
                    if (production != null) assertTrue(sql.contains(" AND " + (production ? "" : "NOT ") + productionExists));
                };
                when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenAnswer(call -> {
                    check.accept(call.getArgument(0));
                    assertArrayEquals(new Object[]{0, 99999}, call.getArgument(1));
                    return Collections.emptyList();
                });
                when(jdbc.queryForObject(anyString(), any(Object[].class), eq(Integer.class))).thenAnswer(call -> {
                    check.accept(call.getArgument(0));
                    assertArrayEquals(new Object[]{}, call.getArgument(1));
                    return 0;
                });
                repository.searchMlInventoryData(filter, 0, 99999);
            }
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void bothDateRangesApplyToListAndCountAndIncludeEndDay() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Accessories filter = new Accessories();
        filter.setStocktakeStartDate("2026-11-15");
        filter.setStocktakeEndDate("2026-11-15");
        filter.setProductionStartDate("2026-10-01");
        filter.setProductionEndDate("2026-10-31");
        Object[] boundaries = {java.sql.Timestamp.valueOf("2026-11-15 00:00:00"),
                java.sql.Timestamp.valueOf("2026-11-16 00:00:00"),
                java.sql.Timestamp.valueOf("2026-10-01 00:00:00"),
                java.sql.Timestamp.valueOf("2026-11-01 00:00:00")};
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenAnswer(call -> {
            String sql = call.getArgument(0);
            assertTrue(sql.contains("df.stocktake_time >= ? and df.stocktake_time < ?"));
            assertTrue(sql.contains("df.instock_time >= ? and df.instock_time < ?"));
            Object[] args = call.getArgument(1);
            assertArrayEquals(boundaries, java.util.Arrays.copyOf(args, 4));
            assertEquals(500, args[4]);
            assertEquals(500, args[5]);
            return Collections.emptyList();
        });
        when(jdbc.queryForObject(anyString(), any(Object[].class), eq(Integer.class))).thenAnswer(call -> {
            String sql = call.getArgument(0);
            assertTrue(sql.contains("fabric_inventory_view v"));
            assertTrue(sql.contains("df.stocktake_time >= ? and df.stocktake_time < ?"));
            assertTrue(sql.contains("df.instock_time >= ? and df.instock_time < ?"));
            assertArrayEquals(boundaries, call.getArgument(1));
            return 0;
        });
        repository.searchMlInventoryData(filter, 500, 500);
    }

    @Test
    void rejectsReversedOrIncompleteDatesBeforeQuerying() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Accessories filter = new Accessories();
        filter.setStocktakeStartDate("2026-11-16");
        filter.setStocktakeEndDate("2026-11-15");
        assertThrows(IllegalArgumentException.class, () -> repository.searchMlInventoryData(filter, 0, 500));
        filter.setStocktakeEndDate(null);
        assertThrows(IllegalArgumentException.class, () -> repository.searchMlInventoryData(filter, 0, 500));
        verifyNoInteractions(jdbc);
    }

    @Test
    void absentProductionDateIsWrittenAsSqlNull() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Fabric row = new Fabric();
        row.setFabricCode("F001");
        row.setFabricBoxCode("R001");
        row.setFabricWeight("12.5");
        row.setStocktakeNumber("9");
        row.setStocktakeTime("2026-11-15 12:30:00");
        assertDoesNotThrow(() -> repository.updateFabricStocktake(row));
        verify(jdbc).update("update fabric_table f join fabric_box_table b on b.fabric_code = f.fabric_code " +
                        "set f.stocktake_number = ?, f.instock_time = ?, f.stocktake_time = ? " +
                        "where f.fabric_code = ? and f.complete = 1 and b.fabric_box_code = ? and b.complete = 1",
                "9", null, "2026-11-15 12:30:00", "F001", "R001");
    }

    @Test
    @SuppressWarnings("unchecked")
    void inventoryReturnsProductionDateFromFabricTableWithoutChangingPagination() throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        ResultSet rs = mock(ResultSet.class);
        when(rs.getString("inventory_instock_time")).thenReturn("2026-10-01");
        when(rs.getString("inventory_stocktake_number")).thenReturn("0.00");
        when(rs.getString("inventory_stocktake_time")).thenReturn("2026-11-15 12:30:00");
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenAnswer(invocation -> {
            String sql = invocation.getArgument(0);
            assertTrue(sql.contains("date_format(f.instock_time, '%Y-%m-%d')"));
            assertTrue(sql.contains("select f.stocktake_number from fabric_table f"));
            assertTrue(sql.contains("date_format(f.stocktake_time, '%Y-%m-%d %H:%i:%s')"));
            assertTrue(sql.contains("f.fabric_code = v.fabric_code"));
            assertTrue(sql.endsWith("limit ?,?"));
            assertArrayEquals(new Object[]{0, 500}, invocation.getArgument(1));
            RowMapper<Fabric> mapper = invocation.getArgument(2);
            return Collections.singletonList(mapper.mapRow(rs, 0));
        });
        when(jdbc.queryForObject(anyString(), any(Object[].class), eq(Integer.class))).thenReturn(1);
        Map<String, Object> result = repository.searchMlInventoryData(new Accessories(), 0, 500);
        assertEquals("2026-10-01", ((List<Fabric>) result.get("data")).get(0).getInstockTime());
        assertEquals("0.00", ((List<Fabric>) result.get("data")).get(0).getStocktakeNumber());
        assertEquals("2026-11-15 12:30:00", ((List<Fabric>) result.get("data")).get(0).getStocktakeTime());
        assertEquals(1, result.get("total"));
    }
}
