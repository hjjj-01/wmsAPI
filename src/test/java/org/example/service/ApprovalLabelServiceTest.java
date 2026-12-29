package org.example.service;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApprovalLabelServiceTest {
    private final NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
    private final PermissionService permissions = mock(PermissionService.class);
    private final ApprovalLabelService service = new ApprovalLabelService(jdbc, permissions);

    @Test
    void printsBySelectionOrderAndDeduplicatesCodes() {
        when(jdbc.queryForList(contains("a.status='APPROVED'"), any(MapSqlParameterSource.class)))
                .thenReturn(Arrays.asList(row(1L, "FL001"), row(2L, "FL002"), row(3L, "FL001")));
        List<Map<String, Object>> labels = service.labels("accessoryNameChange", Arrays.asList(2L, 3L, 1L));
        assertEquals(2, labels.size());
        assertEquals("FL002", labels.get(0).get("flCode"));
        assertEquals("FL001", labels.get(1).get("flCode"));
    }

    @Test
    void rejectedOrObsoleteApprovalsCannotProduceLabels() {
        when(jdbc.queryForList(contains("a.new_width"), any(MapSqlParameterSource.class)))
                .thenReturn(Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> service.labels("fabricInfoChange", Collections.singletonList(2L)));
        verify(jdbc).queryForList(contains("a.new_width"), any(MapSqlParameterSource.class));
    }

    @Test
    void recordsOnlyApprovedRequestsAndUsesAuthenticatedOperator() {
        when(jdbc.queryForList(contains("FOR UPDATE"), any(MapSqlParameterSource.class), eq(Long.class)))
                .thenReturn(Collections.emptyList(), Collections.singletonList(2L));
        when(permissions.findDisplayNameByUsername("tester")).thenReturn("打印人");
        List<Long> ids = Collections.singletonList(2L);
        assertThrows(IllegalArgumentException.class, () -> service.markPrinted("fabricInfoChange", ids, "tester"));
        verify(jdbc, never()).update(anyString(), any(MapSqlParameterSource.class));
        service.markPrinted("fabricInfoChange", ids, "tester");
        verify(jdbc).update(startsWith("UPDATE fl_fabric_info_change"), argThat((MapSqlParameterSource params) ->
                "tester".equals(params.getValue("account")) && "打印人".equals(params.getValue("name")) &&
                        ids.equals(params.getValue("ids"))));
    }

    private Map<String, Object> row(long id, String code) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", id);
        row.put("flCode", code);
        row.put("flAllName", code + "名称");
        return row;
    }
}
