package org.example.repository;

import org.example.model.Accessories;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import static org.mockito.Mockito.*;

class StocktakeCancelRepositoryTest {
    @Test void cancellationPreservesResultsAndCompletionRequiresActiveTask() {
        AccessoriesRepository repository = new AccessoriesRepository();
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        repository.cancelStocktakeAssignment(7);
        verify(jdbc).update("UPDATE fl_stocktaking_table SET complete = 0, user_id = NULL " +
                "WHERE fl_stocktaking_id = ? AND disabled = 0 AND complete = 1", 7);
        Accessories row = new Accessories(); row.setId(7); row.setEndTime("2026-11-24 12:00:00");
        repository.completeCheckTask(row);
        verify(jdbc).update("UPDATE fl_stocktaking_table SET complete = 2 , end_time = ? ,realNumber = ?,remark = ? " +
                "WHERE fl_stocktaking_id = ? AND disabled = 0 AND complete = 1",
                "2026-11-24 12:00:00", null, null, 7);
        verifyNoMoreInteractions(jdbc);
    }
}
