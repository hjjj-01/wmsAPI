package org.example.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.Accessories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterUtils;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.ResultSet;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@SuppressWarnings("unchecked")
class AccessoryStocktakeHistoryTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final NamedParameterJdbcTemplate namedJdbc = mock(NamedParameterJdbcTemplate.class);
    private final AccessoriesRepository repository = new AccessoriesRepository();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        ReflectionTestUtils.setField(repository, "namedParameterJdbcTemplate", namedJdbc);
    }

    @Test
    void mapsCompletionDateAndBothKindsOfIncompleteHistory() throws Exception {
        Accessories completed = item("FL001");
        Accessories pending = item("FL002");
        Accessories noRecord = item("FL003");
        Accessories noDate = item("FL004");
        Accessories sameCode = item("fl001");
        mockInventory(Arrays.asList(completed, pending, noRecord, noDate, sameCode));
        doAnswer(call -> {
            String sql = call.getArgument(0);
            assertTrue(sql.contains("FROM fl_stocktaking_view WHERE disabled = 0"));
            assertTrue(sql.contains("MAX(CASE WHEN complete = 2 THEN end_time END)"));
            SqlParameterSource params = call.getArgument(1);
            assertEquals(new HashSet<>(Arrays.asList("FL001", "FL002", "FL003", "FL004")),
                    new HashSet<>((Collection<String>) params.getValue("codes")));
            RowCallbackHandler handler = call.getArgument(2);
            handler.processRow(history("FL001", 2, "2026-11-26"));
            handler.processRow(history("FL002", 0, null));
            handler.processRow(history("FL004", 1, null));
            return null;
        }).when(namedJdbc).query(anyString(), any(SqlParameterSource.class), any(RowCallbackHandler.class));
        Accessories filter = new ObjectMapper().readValue("{\"includeAccessoryStocktakeHistory\":true}", Accessories.class);

        repository.searchFlInventoryData(filter, 0, 200);

        assertEquals("COMPLETED", completed.getAccessoryStocktakeStatus());
        assertEquals("2026-11-26", completed.getLastAccessoryStocktakeDate());
        assertEquals("2026-11-26", sameCode.getLastAccessoryStocktakeDate());
        assertEquals("NOT_COMPLETED", pending.getAccessoryStocktakeStatus());
        assertNull(pending.getLastAccessoryStocktakeDate());
        assertEquals("NO_RECORD", noRecord.getAccessoryStocktakeStatus());
        assertEquals("COMPLETED", noDate.getAccessoryStocktakeStatus());
        assertNull(noDate.getLastAccessoryStocktakeDate());
    }

    @Test
    void locationHistoryRequiresTheSameAccessoryAndLocationInACompletedCount() throws Exception {
        Accessories counted = item("FL001", "DJ-01");
        Accessories sameAccessory = item("FL001", "DJ-02");
        Accessories sameLocation = item("FL002", "DJ-01");
        mockInventory(Arrays.asList(counted, sameAccessory, sameLocation));
        doAnswer(call -> {
            String sql = call.getArgument(0);
            assertTrue(sql.contains("FROM fl_stocktaking_storage_view"));
            assertTrue(sql.contains("WHERE is_complete = 2"));
            assertTrue(sql.contains("DATE_FORMAT(MAX(end_time)"));
            SqlParameterSource params = call.getArgument(1);
            List<Object[]> pairs = (List<Object[]>) params.getValue("pairs");
            assertEquals(3, pairs.size());
            assertArrayEquals(new Object[]{"FL001", "DJ-01"}, pairs.get(0));
            assertArrayEquals(new Object[]{"FL001", "DJ-02"}, pairs.get(1));
            assertArrayEquals(new Object[]{"FL002", "DJ-01"}, pairs.get(2));
            assertTrue(NamedParameterUtils.substituteNamedParameters(sql, params)
                    .contains("(fl_code, stocktaking_storage) IN ((?, ?), (?, ?), (?, ?))"));

            ResultSet row = mock(ResultSet.class);
            when(row.getString("fl_code")).thenReturn("FL001");
            when(row.getString("stocktaking_storage")).thenReturn("DJ-01");
            when(row.getString("last_completed_time")).thenReturn("2026-11-26 08:30:00");
            RowCallbackHandler handler = call.getArgument(2);
            handler.processRow(row);
            return null;
        }).when(namedJdbc).query(anyString(), any(SqlParameterSource.class), any(RowCallbackHandler.class));
        Accessories filter = new ObjectMapper().readValue("{\"includeLocationStocktakeHistory\":true}", Accessories.class);

        repository.searchFlInventoryData(filter, 0, 200);

        assertEquals(Boolean.TRUE, counted.getLocationStocktaken());
        assertEquals("2026-11-26 08:30:00", counted.getLastLocationStocktakeTime());
        assertEquals(Boolean.FALSE, sameAccessory.getLocationStocktaken());
        assertEquals(Boolean.FALSE, sameLocation.getLocationStocktaken());
        assertNull(counted.getAccessoryStocktakeStatus());
    }

    @Test
    void normalInventorySearchDoesNotLookUpAccessoryStocktakeHistory() {
        Accessories inventory = item("FL001");
        mockInventory(Arrays.asList(inventory));

        repository.searchFlInventoryData(new Accessories(), 0, 200);

        assertNull(inventory.getAccessoryStocktakeStatus());
        assertNull(inventory.getLocationStocktaken());
        verifyNoInteractions(namedJdbc);
    }

    private void mockInventory(List<Accessories> inventory) {
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenReturn(inventory);
        when(jdbc.queryForObject(anyString(), any(Object[].class), eq(Integer.class))).thenReturn(inventory.size());
    }

    private Accessories item(String code) {
        Accessories item = new Accessories();
        item.setFlCode(code);
        return item;
    }

    private Accessories item(String code, String storageCode) {
        Accessories item = item(code);
        item.setStorageCode(storageCode);
        return item;
    }

    private ResultSet history(String code, int completedCount, String date) throws Exception {
        ResultSet row = mock(ResultSet.class);
        when(row.getString("fl_code")).thenReturn(code);
        when(row.getInt("completed_count")).thenReturn(completedCount);
        when(row.getString("last_completed_date")).thenReturn(date);
        return row;
    }
}
