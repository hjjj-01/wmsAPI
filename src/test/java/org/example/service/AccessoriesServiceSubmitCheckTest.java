package org.example.service;

import org.example.model.Accessories;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccessoriesServiceSubmitCheckTest {
    private AccessoriesService service;
    private AccessoriesRepository repository;
    private Accessories accessories;

    @BeforeEach
    void setUp() {
        service = new AccessoriesService();
        repository = mock(AccessoriesRepository.class);
        accessories = new Accessories();
        accessories.setId(1);
        Accessories task = new Accessories();
        task.setComplete(1);
        when(repository.lockStocktakeTask(1)).thenReturn(java.util.Collections.singletonList(task));
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
    }

    @Test
    void updatesInventoryBeforeInsertingFlow() {
        when(repository.submitCheck(accessories)).thenReturn(1);
        when(repository.insertAccessoriesFlowStockTake(accessories)).thenReturn(1);

        assertTrue(service.submitCheck(accessories));

        InOrder inOrder = inOrder(repository);
        inOrder.verify(repository).lockStocktakeTask(1);
        inOrder.verify(repository).submitCheck(accessories);
        inOrder.verify(repository).insertAccessoriesFlowStockTake(accessories);
    }

    @Test
    void throwsAndDoesNotInsertFlowWhenInventoryUpdateFails() {
        when(repository.submitCheck(accessories)).thenReturn(0);

        assertThrows(IllegalStateException.class, () -> service.submitCheck(accessories));

        verify(repository, never()).insertAccessoriesFlowStockTake(accessories);
    }

    @Test
    void throwsWhenFlowInsertFailsSoTransactionCanRollBackInventoryUpdate() {
        when(repository.submitCheck(accessories)).thenReturn(1);
        when(repository.insertAccessoriesFlowStockTake(accessories)).thenReturn(0);

        assertThrows(IllegalStateException.class, () -> service.submitCheck(accessories));
    }
}
