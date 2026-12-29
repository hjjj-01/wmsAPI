package org.example.repository;

import org.example.model.Accessories;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Collections;
import org.springframework.jdbc.core.RowMapper;

import static org.mockito.Mockito.*;

class AccessoriesWeightStocktakeRepositoryTest {
    @Test
    void weightStocktakeQueryExcludesDisabledAccessoryCodes() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class)))
                .thenReturn(Collections.emptyList());
        repository.findWeightStocktakeInventory("A01", null, null, false);
        verify(jdbc).query(argThat(sql -> sql.contains("FROM fl_inventory_table i INNER JOIN fl_detail_table d")
                && sql.contains("d.complete = 1")
                && sql.contains("WHERE i.storage_code = ? AND i.complete = 1")),
                any(Object[].class), any(RowMapper.class));
    }

    @Test
    void updateTargetsReferenceAndServerTimeForTheExactActiveInventoryRow() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Accessories inventory = new Accessories();
        inventory.setId(7);
        inventory.setStorageCode("A01");
        inventory.setFlCode("FL01");
        inventory.setTotalWeight(new BigDecimal("3.75"));
        repository.updateWeightStocktakeReference(inventory, new BigDecimal("2.50"));
        verify(jdbc).update("UPDATE fl_inventory_table SET virtual_number = ?, stocktake_weight = ?, stocktake_time = CURRENT_TIMESTAMP " +
                        "WHERE fl_inventory_id = ? AND storage_code = ? AND fl_code = ? AND complete = 1",
                new BigDecimal("2.50"), new BigDecimal("3.75"), 7, "A01", "FL01");
        verifyNoMoreInteractions(jdbc);
    }
}
