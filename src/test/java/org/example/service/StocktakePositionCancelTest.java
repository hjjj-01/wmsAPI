package org.example.service;

import org.example.model.Accessories;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StocktakePositionCancelTest {
    AccessoriesService service;
    AccessoriesRepository repository;
    PlatformTransactionManager manager;
    @BeforeEach void setup() {
        repository = mock(AccessoriesRepository.class);
        AccessoriesService target = new AccessoriesService();
        ReflectionTestUtils.setField(target, "accessoriesRepository", repository);
        manager = mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        ProxyFactory proxy = new ProxyFactory(target);
        proxy.addAdvice(new TransactionInterceptor(manager, new AnnotationTransactionAttributeSource()));
        service = (AccessoriesService) proxy.getProxy();
    }
    Accessories task(int id, int state) {
        Accessories row = new Accessories(); row.setId(id); row.setComplete(state);
        row.setStorageCode("A01"); row.setFlCode(""); row.setFlUnit("个"); return row;
    }
    @Test void deduplicatesDetailSelectionsAndChecksWholeBatchBeforeWrites() {
        when(repository.lockStocktakePositionTask(1)).thenReturn(Collections.singletonList(task(1, 1)));
        when(repository.lockStocktakePositionTask(2)).thenReturn(Collections.singletonList(task(2, 1)));
        when(repository.cancelStocktakePositionAssignment(anyInt())).thenReturn(1);
        assertEquals(2, service.cancelStockTakePositionAssignment(Arrays.asList(2, 1, 2)));
        org.mockito.InOrder order = inOrder(repository);
        order.verify(repository).lockStocktakePositionTask(1);
        order.verify(repository).lockStocktakePositionTask(2);
        order.verify(repository).cancelStocktakePositionAssignment(1);
        order.verify(repository).cancelStocktakePositionAssignment(2);
        verifyNoMoreInteractions(repository);
        verify(manager).commit(any());
    }
    @Test void rejectsPendingCompletedAndMissingTasks() {
        for (int state : new int[]{0, 2}) {
            when(repository.lockStocktakePositionTask(1)).thenReturn(Collections.singletonList(task(1, state)));
            assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakePositionAssignment(Collections.singletonList(1)));
        }
        when(repository.lockStocktakePositionTask(1)).thenReturn(Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakePositionAssignment(Collections.singletonList(1)));
        verify(repository, never()).cancelStocktakePositionAssignment(anyInt());
    }
    @Test void failedCancellationRollsBackWholeBatch() {
        when(repository.lockStocktakePositionTask(anyInt())).thenReturn(Collections.singletonList(task(1, 1)));
        when(repository.cancelStocktakePositionAssignment(1)).thenReturn(1);
        assertThrows(IllegalStateException.class, () -> service.cancelStockTakePositionAssignment(Arrays.asList(1, 2)));
        verify(manager).rollback(any());
        verify(manager, never()).commit(any());
    }
    @Test void cancelledTaskCannotBeCompletedByStalePdaPage() {
        assertThrows(IllegalStateException.class, () -> service.submitStocktakePosition(Collections.singletonList(task(1, 1))));
        verify(repository, never()).submitStocktakePosition(anyList());
        verify(manager).rollback(any());
    }
    @Test void detailFailureRollsBackCompletion() {
        when(repository.updateStockTakingStuatus(anyList())).thenReturn(1);
        assertThrows(IllegalStateException.class, () -> service.submitStocktakePosition(Collections.singletonList(task(1, 1))));
        verify(manager).rollback(any());
    }
    @Test void rejectsInvalidSelectionBeforeDatabaseAccess() {
        assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakePositionAssignment(null));
        assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakePositionAssignment(Collections.emptyList()));
        assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakePositionAssignment(Arrays.asList(1, null)));
        assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakePositionAssignment(Collections.singletonList(-1)));
        verifyNoInteractions(repository);
    }
}
