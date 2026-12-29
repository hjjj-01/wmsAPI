package org.example.repository;

import org.example.DTO.LocationDriftRequest;
import org.example.service.LocationDriftService;
import org.example.service.PermissionService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LocationDriftExportTest {
    @Test
    void exportsEveryMatchingRowWithTheSameFiltersAndSortAsTheList() {
        LocationDriftRequest filter = new LocationDriftRequest();
        filter.storageCode = " DJ-01 ";
        filter.flCode = "FL";
        filter.flAllName = "树脂扣";
        filter.operatorName = "核验人";
        filter.status = "MISSING";
        filter.batchId = "sample-batch";
        filter.startDate = "2026-12-01";
        filter.endDate = "2026-12-05";
        filter.pageNum = 2;
        filter.pageSize = 20;
        Object[] expected = {"DJ-01", "FL", "树脂扣", "核验人", "MISSING", "sample-batch",
                Timestamp.valueOf("2026-12-01 00:00:00"), Timestamp.valueOf("2026-12-06 00:00:00")};
        List<String> sql = new ArrayList<>();
        List<Map<String, Object>> allRows = Collections.nCopies(237, Collections.singletonMap("id", 1L));
        JdbcTemplate jdbc = mock(JdbcTemplate.class, call -> {
            Object[] args = java.util.Arrays.copyOfRange(call.getArguments(), 1, call.getArguments().length);
            if ("queryForMap".equals(call.getMethod().getName())) {
                assertArrayEquals(expected, args);
                return Collections.singletonMap("total", 237);
            }
            assertEquals("queryForList", call.getMethod().getName());
            String query = call.getArgument(0);
            sql.add(query);
            assertTrue(query.contains("check_status = ?"));
            assertTrue(query.contains("batch_id = ?"));
            assertTrue(query.contains("check_time >= ? AND check_time < ?"));
            if (query.endsWith(" LIMIT ?, ?")) {
                assertArrayEquals(expected, java.util.Arrays.copyOf(args, expected.length));
                assertEquals(20L, args[expected.length]);
                assertEquals(20, args[expected.length + 1]);
                return allRows.subList(0, 20);
            }
            assertArrayEquals(expected, args);
            return allRows;
        });
        LocationDriftService service = new LocationDriftService(new LocationDriftRepository(jdbc, mock(AccessoriesRepository.class)), mock(PermissionService.class));

        service.list(filter);
        assertEquals(237, service.exportRecords(filter).size());
        assertEquals(sql.get(1) + " LIMIT ?, ?", sql.get(0));
    }

    @Test
    void invalidDateRangeCannotBeExported() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        LocationDriftService service = new LocationDriftService(new LocationDriftRepository(jdbc, mock(AccessoriesRepository.class)), mock(PermissionService.class));
        LocationDriftRequest filter = new LocationDriftRequest();
        filter.startDate = "2026-12-05";
        filter.endDate = "2026-12-01";
        assertThrows(IllegalArgumentException.class, () -> service.exportRecords(filter));
        verifyNoInteractions(jdbc);
    }
}
