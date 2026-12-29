package org.example.repository;

import org.example.model.Accessories;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccessoryInventorySearchTest {
    @Test
    @SuppressWarnings("unchecked")
    void combinesExactCodeAndFuzzyFieldsWithMatchingCountAndPagination() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Accessories filter = new Accessories();
        filter.setFlCode("FL001");
        filter.setFlName(" 树脂扣 ");
        filter.setFlColor("黑色");
        filter.setFlType("0.6*145cm' OR 1=1 --");
        Object[] expected = {"FL001", "%树脂扣%", "%黑色%", "%0.6*145cm' OR 1=1 --%"};

        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenAnswer(call -> {
            String sql = call.getArgument(0);
            assertFilters(sql);
            assertTrue(sql.contains("order by v.fl_code, v.storage_code limit ?,?"));
            Object[] args = call.getArgument(1);
            assertArrayEquals(expected, Arrays.copyOf(args, 4));
            assertEquals(20, args[4]);
            assertEquals(20, args[5]);
            return Collections.emptyList();
        });
        when(jdbc.queryForObject(anyString(), any(Object[].class), eq(Integer.class))).thenAnswer(call -> {
            assertFilters(call.getArgument(0));
            assertArrayEquals(expected, call.getArgument(1));
            return 42;
        });
        assertEquals(42, repository.searchFlInventoryData(filter, 20, 20).get("total"));
    }

    private void assertFilters(String sql) {
        assertTrue(sql.contains("v.fl_code = ?"));
        assertTrue(sql.contains("v.fl_name like ?"));
        assertTrue(sql.contains("v.fl_color like ?"));
        assertTrue(sql.contains("v.fl_type like ?"));
        assertTrue(sql.contains("d_active.complete = 1"));
        assertTrue(sql.contains("v.storage_number > 0"));
        assertFalse(sql.contains("OR 1=1"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void allowsNameOnlyAndIgnoresBlankOptionalFilters() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Accessories filter = new Accessories();
        filter.setFlName("腰绳");
        filter.setFlColor("  ");
        filter.setFlType("");
        when(jdbc.query(anyString(), any(Object[].class), any(RowMapper.class))).thenAnswer(call -> {
            String sql = call.getArgument(0);
            assertTrue(sql.contains("v.fl_name like ?"));
            assertFalse(sql.contains("v.fl_code = ?"));
            assertFalse(sql.contains("v.fl_color like ?"));
            assertFalse(sql.contains("v.fl_type like ?"));
            assertArrayEquals(new Object[]{"%腰绳%", 0, 20}, call.getArgument(1));
            return Collections.emptyList();
        });
        when(jdbc.queryForObject(anyString(), any(Object[].class), eq(Integer.class))).thenReturn(0);
        assertEquals(0, repository.searchFlInventoryData(filter, 0, 20).get("total"));
    }
}
