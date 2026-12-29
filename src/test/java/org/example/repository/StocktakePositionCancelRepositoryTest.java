package org.example.repository;

import org.example.model.Accessories;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Collections;
import static org.mockito.Mockito.*;

class StocktakePositionCancelRepositoryTest {
    @Test void cancellationOnlyResetsAssignmentAndCompletionRequiresActiveTask() {
        AccessoriesRepository repository = new AccessoriesRepository();
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        repository.cancelStocktakePositionAssignment(7);
        verify(jdbc).update("UPDATE fl_stocktaking_storage_table " +
                "SET user_id = NULL, create_time = NULL, end_time = NULL, is_complete = 0 " +
                "WHERE stocktaking_storage_id = ? AND is_complete = 1", 7);
        Accessories row = new Accessories(); row.setId(7); row.setStorageCode("A01"); row.setEndTime("2026-11-24 12:00:00");
        repository.updateStockTakingStuatus(Collections.singletonList(row));
        verify(jdbc).update("update fl_stocktaking_storage_table set is_complete = 2,end_time = ? " +
                "where stocktaking_storage_id = ? and stocktaking_storage = ? and is_complete = 1",
                "2026-11-24 12:00:00", 7, "A01");
        verifyNoMoreInteractions(jdbc);
    }
}
