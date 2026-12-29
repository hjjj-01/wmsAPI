package org.example.service;

import org.example.model.Fabric;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.SimpleTransactionStatus;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FabricBatchTransferTest {
    private AccessoriesRepository repository;
    private AccessoriesService service;
    private PlatformTransactionManager manager;
    private TransactionStatus status;

    @BeforeEach
    void setup() {
        repository = mock(AccessoriesRepository.class);
        AccessoriesService target = new AccessoriesService();
        ReflectionTestUtils.setField(target, "accessoriesRepository", repository);
        manager = mock(PlatformTransactionManager.class);
        status = new SimpleTransactionStatus();
        when(manager.getTransaction(any())).thenReturn(status);
        ProxyFactory proxy = new ProxyFactory(target);
        proxy.addAdvice(new TransactionInterceptor(manager, new AnnotationTransactionAttributeSource()));
        service = (AccessoriesService) proxy.getProxy();
    }

    private Fabric row(String code, String rack) {
        Fabric f = new Fabric(); f.setFabricCode(code); f.setFabricBoxCode(rack); return f;
    }

    private List<Fabric> selections() { return Arrays.asList(row("F2", "R2"), row(" F1 ", " R1 ")); }

    private void available() {
        when(repository.existsFabricStorageCode("R3")).thenReturn(true);
        when(repository.lockActiveFabricRacks("F1")).thenReturn(Collections.singletonList("R1"));
        when(repository.lockActiveFabricRacks("F2")).thenReturn(Collections.singletonList("R2"));
        when(repository.transferSelectedFabricRack(anyString(), anyString(), eq("R3"))).thenReturn(1);
        when(repository.insertFabricFlow(any(Fabric.class), eq("transfer"))).thenReturn(1);
    }

    @Test
    void validatesAndLocksAllBeforeTransfersAndWritesZeroDeltaFlows() {
        available();
        assertEquals(2, service.batchFabricTransfer(selections(), " R3 ", "张三"));
        org.mockito.InOrder order = inOrder(repository);
        order.verify(repository).existsFabricStorageCode("R3");
        order.verify(repository).lockActiveFabricRacks("F1");
        order.verify(repository).lockActiveFabricRacks("F2");
        for (int i = 1; i <= 2; i++) {
            final String code = "F" + i, rack = "R" + i;
            order.verify(repository).transferSelectedFabricRack(code, rack, "R3");
            order.verify(repository).insertFabricFlow(argThat(f -> code.equals(f.getFabricCode())
                    && rack.equals(f.getOldStorageCode()) && "R3".equals(f.getNewStorageCode())
                    && "0".equals(f.getFabricWeightDiff()) && "张三".equals(f.getCreateOperator())
                    && f.getCreateTime() != null), eq("transfer"));
        }
        verifyNoMoreInteractions(repository);
        verify(manager).commit(status);
    }

    @Test
    void rejectsInvalidEmptyDuplicateAndSameRackRequestsBeforeDatabaseAccess() {
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricTransfer(null, "R3", "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricTransfer(Collections.emptyList(), "R3", "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricTransfer(Collections.nCopies(501, row("F1", "R1")), "R3", "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricTransfer(selections(), " ", "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricTransfer(Collections.singletonList(null), "R3", "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricTransfer(Collections.singletonList(row("F1", "")), "R3", "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricTransfer(Arrays.asList(row("F1", "R1"), row(" F1 ", "R2")), "R3", "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricTransfer(selections(), "R1", "张三"));
        verifyNoInteractions(repository);
    }

    @Test
    void nonexistentTargetPreventsAllWrites() {
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricTransfer(selections(), "R3", "张三"));
        verify(repository).existsFabricStorageCode("R3");
        verifyNoMoreInteractions(repository);
    }

    @Test
    void staleMissingOrDuplicateSourcePreventsAllWrites() {
        available();
        for (List<String> racks : Arrays.asList(Collections.<String>emptyList(),
                Collections.singletonList("OTHER"), Arrays.asList("R2", "R2"))) {
            when(repository.lockActiveFabricRacks("F2")).thenReturn(racks);
            assertThrows(IllegalArgumentException.class, () -> service.batchFabricTransfer(selections(), "R3", "张三"));
        }
        verify(repository, never()).transferSelectedFabricRack(anyString(), anyString(), anyString());
        verify(repository, never()).insertFabricFlow(any(Fabric.class), anyString());
    }

    @Test
    void secondTransferFailureRollsBackBatch() {
        available();
        when(repository.transferSelectedFabricRack("F2", "R2", "R3")).thenReturn(0);
        assertThrows(IllegalStateException.class, () -> service.batchFabricTransfer(selections(), "R3", "张三"));
        verify(repository).transferSelectedFabricRack("F1", "R1", "R3");
        verify(manager).rollback(status);
        verify(manager, never()).commit(any());
    }

    @Test
    void secondFlowFailureRollsBackBatch() {
        available();
        when(repository.insertFabricFlow(any(Fabric.class), eq("transfer"))).thenReturn(1, 0);
        assertThrows(IllegalStateException.class, () -> service.batchFabricTransfer(selections(), "R3", "张三"));
        verify(repository).transferSelectedFabricRack("F2", "R2", "R3");
        verify(manager).rollback(status);
        verify(manager, never()).commit(any());
    }
}
