package org.example.repository;

import org.example.model.Fabric;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Collections;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FabricBaseRepositoryTest {
    @Test
    void appliesFabricFiltersToListAndCount() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Fabric filter = new Fabric();
        filter.setFabricCode("FA"); filter.setFabricName("棉"); filter.setFabricColor("黑");
        filter.setFabricSpec("40S"); filter.setComplete(1); filter.setHasFabricBox(true); filter.setPageSize(200);
        when(jdbc.query(anyString(), any(Object[].class), any(org.springframework.jdbc.core.RowMapper.class)))
                .thenReturn(Collections.emptyList());
        when(jdbc.queryForObject(anyString(), any(Object[].class), eq(Integer.class))).thenReturn(0);
        assertDoesNotThrow(() -> repository.selectFabricBaseList(0, filter));
        verify(jdbc).query(argThat(sql -> sql.contains("fabric_code LIKE") && sql.contains("fabric_name LIKE")
                && sql.contains("fabric_color LIKE") && sql.contains("fabric_spec LIKE")
                && sql.contains("f.complete = ?") && sql.contains("EXISTS (SELECT 1 FROM fabric_box_table")
                && sql.contains("fabric_box_code") && sql.contains("LIMIT ?, ?")), any(Object[].class),
                any(org.springframework.jdbc.core.RowMapper.class));
        verify(jdbc).queryForObject(argThat(sql -> sql.startsWith("SELECT COUNT(*)") && sql.contains("complete = ?")),
                any(Object[].class), eq(Integer.class));
    }
}
