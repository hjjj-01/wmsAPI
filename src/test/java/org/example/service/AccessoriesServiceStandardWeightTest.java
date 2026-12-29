package org.example.service;

import org.example.model.Accessories;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccessoriesServiceStandardWeightTest {
    private AccessoriesService service;
    private AccessoriesRepository repository;

    @BeforeEach
    void setUp() {
        service = new AccessoriesService();
        repository = mock(AccessoriesRepository.class);
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
    }

    @Test
    void calculatesAndRoundsStandardWeightToFourDecimals() {
        Accessories current = new Accessories();
        current.setFlCode("FL0001");
        current.setFlAllName("测试辅料");
        when(repository.findActiveAccessoryStandardWeight("FL0001")).thenReturn(current);
        when(repository.updateActiveAccessoryStandardWeight(
                "FL0001", new BigDecimal("0.3333"), 3, "张三")).thenReturn(1);

        Accessories request = new Accessories();
        request.setFlCode(" FL0001 ");
        request.setTotalPieces(3);
        request.setTotalWeight(BigDecimal.ONE);
        request.setStandardUser("张三");

        Accessories result = service.updateAccessoryStandardWeight(request);

        assertEquals(new BigDecimal("0.3333"), result.getStandardWeight());
        assertEquals(3, result.getStandardNumber());
        assertEquals("张三", result.getStandardUser());
        verify(repository).updateActiveAccessoryStandardWeight(
                "FL0001", new BigDecimal("0.3333"), 3, "张三");
    }

    @Test
    void rejectsNonPositivePiecesBeforeUpdating() {
        Accessories current = new Accessories();
        current.setFlCode("FL0001");
        when(repository.findActiveAccessoryStandardWeight("FL0001")).thenReturn(current);

        Accessories request = new Accessories();
        request.setFlCode("FL0001");
        request.setTotalPieces(0);
        request.setTotalWeight(new BigDecimal("10"));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateAccessoryStandardWeight(request));
        verify(repository, never()).updateActiveAccessoryStandardWeight(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(BigDecimal.class),
                org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void rejectsMissingOrDisabledAccessory() {
        when(repository.findActiveAccessoryStandardWeight("FL0002")).thenReturn(null);
        Accessories request = new Accessories();
        request.setFlCode("FL0002");

        assertThrows(IllegalArgumentException.class,
                () -> service.getAccessoryStandardWeight(request));
    }
}
