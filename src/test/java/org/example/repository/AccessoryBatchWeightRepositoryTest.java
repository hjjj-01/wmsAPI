package org.example.repository;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccessoryBatchWeightRepositoryTest {
    @Test
    void batchWriteIsLimitedToWeightPersonAndClearingCountOnSelectedActiveRows() {
        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "namedParameterJdbcTemplate", jdbc);
        repository.batchUpdateAccessoryStandardWeight(Arrays.asList(1, 2), new BigDecimal("2.5000"), "李四");
        ArgumentCaptor<SqlParameterSource> params = ArgumentCaptor.forClass(SqlParameterSource.class);
        verify(jdbc).update(eq("UPDATE fl_detail_table SET standard_weight = :weight, standard_user = :operator, standard_number = NULL " +
                "WHERE fl_id IN (:ids) AND complete = 1"), params.capture());
        assertEquals(Arrays.asList(1, 2), params.getValue().getValue("ids"));
        assertEquals(new BigDecimal("2.5000"), params.getValue().getValue("weight"));
        assertEquals("李四", params.getValue().getValue("operator"));
        verifyNoMoreInteractions(jdbc);
    }
}
