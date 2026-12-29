package org.example.service;

import org.example.model.OriginOrder;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccessoriesServiceUrgentTest {
    private AccessoriesRepository repository;
    private AccessoriesService service;

    @BeforeEach
    void setUp() {
        repository = mock(AccessoriesRepository.class);
        service = new AccessoriesService();
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
    }

    @Test
    void updatesUrgentFlagForActiveSourceOrder() {
        OriginOrder order = new OriginOrder();
        order.setMainId(1001);
        order.setIsUrgent(1);
        when(repository.updateSourceOrderUrgent(1001, 1)).thenReturn(1);

        assertTrue(service.updateSourceOrderUrgent(order));

        verify(repository).updateSourceOrderUrgent(1001, 1);
    }

    @Test
    void rejectsInvalidUrgentFlag() {
        OriginOrder order = new OriginOrder();
        order.setMainId(1001);
        order.setIsUrgent(2);

        assertThrows(IllegalArgumentException.class,
                () -> service.updateSourceOrderUrgent(order));

        verify(repository, never()).updateSourceOrderUrgent(1001, 2);
    }

    @Test
    void updatesAndTrimsSpecialSituation() {
        OriginOrder order = new OriginOrder();
        order.setMainId(1001);
        order.setUnexpectedSituation("  缺料（处理方案：等待到货）  ");
        when(repository.updateSourceOrderSpecialSituation(
                1001, "缺料（处理方案：等待到货）")).thenReturn(1);

        assertTrue(service.updateSourceOrderSpecialSituation(order));

        verify(repository).updateSourceOrderSpecialSituation(
                1001, "缺料（处理方案：等待到货）");
    }

    @Test
    void clearsSpecialSituationWithBlankValue() {
        OriginOrder order = new OriginOrder();
        order.setMainId(1001);
        order.setUnexpectedSituation("   ");
        when(repository.updateSourceOrderSpecialSituation(1001, null)).thenReturn(1);

        assertTrue(service.updateSourceOrderSpecialSituation(order));

        verify(repository).updateSourceOrderSpecialSituation(1001, null);
    }

    @Test
    void rejectsSpecialSituationOver255Characters() {
        OriginOrder order = new OriginOrder();
        order.setMainId(1001);
        order.setUnexpectedSituation(String.join("", java.util.Collections.nCopies(256, "a")));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateSourceOrderSpecialSituation(order));

        verify(repository, never()).updateSourceOrderSpecialSituation(
                org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.any());
    }
}
