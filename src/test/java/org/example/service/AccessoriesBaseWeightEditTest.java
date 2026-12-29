package org.example.service;

import org.example.model.Accessories;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccessoriesBaseWeightEditTest {
    @Test
    void savesRoundedWeightAndOperatorAndClearsCount() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        AccessoriesService service = new AccessoriesService();
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
        Accessories request = new Accessories();
        request.setFlCode("FL001");
        request.setFlName("纽扣");
        request.setFlColor("黑");
        request.setFlType("10mm");
        request.setSupplier("甲供应商");
        request.setFlUnit("个");
        request.setStandardWeight(new BigDecimal("1.2346"));
        request.setStandardUser("张三");
        request.setStandardNumber(999);
        repository.updateFlBase(request);
        verify(jdbc).update("update fl_detail_table set fl_name = ?,fl_color = ?,fl_type = ?,fl_all_name = ?," +
                        "supplier = ?,fl_unit = ?,standard_weight = ?,standard_user = ?,standard_number = NULL"
                        + " where fl_code = ? and complete = 1",
                "纽扣", "黑", "10mm", "纽扣黑10mm", "甲供应商", "个",
                new BigDecimal("1.2346"), "张三", "FL001");
        verifyNoMoreInteractions(jdbc);
    }

    @Test
    void omittedWeightPreservesMeasurementFields() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AccessoriesRepository repository = new AccessoriesRepository();
        ReflectionTestUtils.setField(repository, "jdbcTemplate", jdbc);
        Accessories request = new Accessories();
        request.setFlCode("FL001");
        request.setSupplier("甲供应商");
        request.setFlName("纽扣");
        request.setFlColor("黑");
        request.setFlType("10mm");
        request.setStandardUser("张三");
        repository.updateFlBase(request);
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).update(sql.capture(), any(), any(), any(), any(), any(), any(), any());
        assertFalse(sql.getValue().contains("standard_"));
    }

    @Test
    void rejectsNonPositiveRoundedWeightAndMissingOperator() {
        AccessoriesRepository repository = mock(AccessoriesRepository.class);
        AccessoriesService service = new AccessoriesService();
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
        Accessories request = new Accessories();
        request.setSupplier("甲供应商");
        request.setFlName("纽扣");
        request.setFlColor("黑");
        request.setFlType("10mm");
        request.setStandardUser("张三");
        for (String weight : new String[]{"0", "-1", "0.00001"}) {
            request.setStandardWeight(new BigDecimal(weight));
            assertThrows(IllegalArgumentException.class, () -> service.updateFlBase(request));
        }
        request.setStandardWeight(BigDecimal.ONE);
        request.setStandardUser(null);
        assertThrows(IllegalArgumentException.class, () -> service.updateFlBase(request));
        verifyNoInteractions(repository);
    }
}
