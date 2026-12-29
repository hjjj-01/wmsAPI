package org.example.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.Storage;
import org.example.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SuppressWarnings("unchecked")
class ManagementFilterRepositoryTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final AccessoriesRepository repository = new AccessoriesRepository();

    ManagementFilterRepositoryTest() {
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
    }

    @Test
    void locationCodeFiltersResultsAndTotal() {
        Storage filter = new Storage();
        filter.setStorageCode(" DJ-05 ");
        filter.setPageSize(200);
        String where = " FROM fl_storage_table WHERE 1=1 AND storage_code LIKE CONCAT('%', ?, '%')";
        when(jdbc.queryForObject(eq("SELECT COUNT(*)" + where), aryEq(new Object[]{"DJ-05"}), eq(Integer.class)))
                .thenReturn(12);

        assertEquals(12, repository.selectPositionList(filter, 0).get("total"));
        verify(jdbc).query(eq("SELECT *" + where + " LIMIT ?, ?"), aryEq(new Object[]{"DJ-05", 0, 200}), any(RowMapper.class));
    }

    @Test
    void userKeywordMatchesNameOrAccountWithinActiveUsers() throws Exception {
        User filter = new ObjectMapper().readValue("{\"searchKeyword\":\" sample \",\"pageSize\":100}", User.class);
        String where = " FROM user_table WHERE user_status = 1" +
                " AND (nick_name LIKE CONCAT('%', ?, '%') OR user_name LIKE CONCAT('%', ?, '%'))";
        when(jdbc.queryForObject(eq("SELECT COUNT(*)" + where), aryEq(new Object[]{"sample", "sample"}), eq(Integer.class)))
                .thenReturn(0);

        assertEquals(0, repository.selectUserList(filter, 0).get("total"));
        verify(jdbc).query(eq("SELECT *" + where + " LIMIT ?, ?"),
                aryEq(new Object[]{"sample", "sample", 0, 100}), any(RowMapper.class));
    }

    @Test
    void existingNicknameFilterStillMatchesOnlyNickname() {
        User filter = new User();
        filter.setNickName("测试");
        filter.setSearchKeyword(" ");
        filter.setPageSize(50);
        String where = " FROM user_table WHERE user_status = 1 AND nick_name LIKE CONCAT('%', ?, '%')";
        when(jdbc.queryForObject(eq("SELECT COUNT(*)" + where), aryEq(new Object[]{"测试"}), eq(Integer.class)))
                .thenReturn(1);

        assertEquals(1, repository.selectUserList(filter, 0).get("total"));
        verify(jdbc).query(eq("SELECT *" + where + " LIMIT ?, ?"), aryEq(new Object[]{"测试", 0, 50}), any(RowMapper.class));
    }
}
