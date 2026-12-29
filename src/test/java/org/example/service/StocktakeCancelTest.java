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

class StocktakeCancelTest {
    AccessoriesService service;
    AccessoriesRepository repository;
    FeiShuPushService push;
    PlatformTransactionManager manager;

    @BeforeEach void setup() {
        repository = mock(AccessoriesRepository.class);
        push = mock(FeiShuPushService.class);
        AccessoriesService target = new AccessoriesService();
        ReflectionTestUtils.setField(target, "accessoriesRepository", repository);
        ReflectionTestUtils.setField(target, "feiShuPushService", push);
        manager = mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        ProxyFactory proxy = new ProxyFactory(target);
        proxy.addAdvice(new TransactionInterceptor(manager, new AnnotationTransactionAttributeSource()));
        service = (AccessoriesService) proxy.getProxy();
    }

    Accessories task(int id, int state) {
        Accessories row = new Accessories(); row.setId(id); row.setComplete(state); return row;
    }

    @Test void validatesAndLocksEntireBatchBeforeCancellingUniqueTasks() {
        when(repository.lockStocktakeTask(1)).thenReturn(Collections.singletonList(task(1, 1)));
        when(repository.lockStocktakeTask(2)).thenReturn(Collections.singletonList(task(2, 1)));
        when(repository.cancelStocktakeAssignment(anyInt())).thenReturn(1);
        assertEquals(2, service.cancelStockTakeAssignment(Arrays.asList(2, 1, 2)));
        org.mockito.InOrder order = inOrder(repository);
        order.verify(repository).lockStocktakeTask(1);
        order.verify(repository).lockStocktakeTask(2);
        order.verify(repository).cancelStocktakeAssignment(1);
        order.verify(repository).cancelStocktakeAssignment(2);
        verifyNoMoreInteractions(repository);
        verifyNoInteractions(push);
        verify(manager).commit(any());
    }

    @Test void rejectsPendingCompletedAndMissingTasksWithoutAnyCancellation() {
        when(repository.lockStocktakeTask(1)).thenReturn(Collections.singletonList(task(1, 1)));
        for (int state : new int[]{0, 2}) {
            when(repository.lockStocktakeTask(2)).thenReturn(Collections.singletonList(task(2, state)));
            assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakeAssignment(Arrays.asList(1, 2)));
        }
        when(repository.lockStocktakeTask(2)).thenReturn(Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakeAssignment(Arrays.asList(1, 2)));
        verify(repository, never()).cancelStocktakeAssignment(anyInt());
    }

    @Test void failedCancellationRollsBackWholeBatch() {
        when(repository.lockStocktakeTask(anyInt())).thenReturn(Collections.singletonList(task(1, 1)));
        when(repository.cancelStocktakeAssignment(1)).thenReturn(1);
        assertThrows(IllegalStateException.class, () -> service.cancelStockTakeAssignment(Arrays.asList(1, 2)));
        verify(manager).rollback(any());
        verify(manager, never()).commit(any());
    }

    @Test void cancelledTaskCannotUpdateInventoryOrCompleteOrPush() {
        when(repository.lockStocktakeTask(1)).thenReturn(Collections.singletonList(task(1, 0)));
        assertThrows(IllegalStateException.class, () -> service.submitCheck(task(1, 1)));
        assertThrows(IllegalStateException.class, () -> service.completeCheckTask(task(1, 1)));
        verify(repository, never()).submitCheck(any());
        verify(repository, never()).insertAccessoriesFlowStockTake(any());
        verify(repository, never()).completeCheckTask(any());
        verifyNoInteractions(push);
        verify(manager, times(2)).rollback(any());
    }

    @Test void completionChecksTaskAndUpdatesBeforeExistingNotification() {
        Accessories request = task(1, 1);
        when(repository.lockStocktakeTask(1)).thenReturn(Collections.singletonList(request));
        when(repository.completeCheckTask(request)).thenReturn(1);
        assertTrue(service.completeCheckTask(request));
        org.mockito.InOrder order = inOrder(repository, push);
        order.verify(repository).lockStocktakeTask(1);
        order.verify(repository).completeCheckTask(request);
        order.verify(push).sendToBitable(null, null, null);
        verify(manager).commit(any());
    }

    @Test void failedCompletionDoesNotSendNotification() {
        when(repository.lockStocktakeTask(1)).thenReturn(Collections.singletonList(task(1, 1)));
        assertThrows(IllegalStateException.class, () -> service.completeCheckTask(task(1, 1)));
        verifyNoInteractions(push);
        verify(manager).rollback(any());
    }

    @Test void rejectsInvalidIdsAndOldPdaRequestsWithoutTaskId() {
        assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakeAssignment(null));
        assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakeAssignment(Collections.emptyList()));
        assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakeAssignment(Arrays.asList(1, null)));
        assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakeAssignment(Collections.singletonList(-1)));
        assertThrows(IllegalArgumentException.class, () -> service.cancelStockTakeAssignment(Collections.nCopies(501, 1)));
        assertThrows(IllegalArgumentException.class, () -> service.submitCheck(new Accessories()));
        assertThrows(IllegalArgumentException.class, () -> service.completeCheckTask(new Accessories()));
        verifyNoInteractions(repository, push);
    }
}
