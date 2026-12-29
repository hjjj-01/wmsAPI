package org.example.service;

import org.example.model.Fabric;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FabricBatchDelistTest {
    private AccessoriesRepository repository;
    private AccessoriesService service;
    private Fabric row(String code, String rack) {
        Fabric row = new Fabric(); row.setFabricCode(code); row.setFabricBoxCode(rack); return row;
    }
    @BeforeEach
    void setup() {
        repository = mock(AccessoriesRepository.class);
        service = new AccessoriesService();
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
        when(repository.insertFabricFlow(any(Fabric.class), eq("delist"))).thenReturn(1);
    }
    @Test
    void locksAllSelectionsBeforeUpdatingOnlySelectedRacks() {
        when(repository.lockActiveFabricRacks("F1")).thenReturn(Collections.singletonList("R1"));
        when(repository.lockActiveFabricRacks("F2")).thenReturn(Collections.singletonList("R2"));
        when(repository.delistSelectedFabricRack(anyString(), anyString())).thenReturn(1);
        assertEquals(2, service.batchFabricDelist(Arrays.asList(row("F2", "R2"), row(" F1 ", " R1 ")), "张三"));
        org.mockito.InOrder order = inOrder(repository);
        order.verify(repository).lockActiveFabricRacks("F1");
        order.verify(repository).lockActiveFabricRacks("F2");
        order.verify(repository).delistSelectedFabricRack("F1", "R1");
        order.verify(repository).insertFabricFlow(argThat(f -> "F1".equals(f.getFabricCode())
                && "R1".equals(f.getOldStorageCode()) && f.getNewStorageCode() == null
                && "0".equals(f.getFabricWeightDiff()) && "张三".equals(f.getCreateOperator())
                && f.getCreateTime() != null), eq("delist"));
        order.verify(repository).delistSelectedFabricRack("F2", "R2");
        order.verify(repository).insertFabricFlow(argThat(f -> "F2".equals(f.getFabricCode())
                && "R2".equals(f.getOldStorageCode()) && f.getNewStorageCode() == null
                && "0".equals(f.getFabricWeightDiff())), eq("delist"));
        verifyNoMoreInteractions(repository);
    }
    @Test
    void changedMissingOrDuplicatedRackPreventsAllWrites() {
        when(repository.lockActiveFabricRacks("F1")).thenReturn(Collections.singletonList("R1"));
        for (List<String> racks : Arrays.asList(Collections.<String>emptyList(),
                Collections.singletonList("OTHER"), Arrays.asList("R2", "R2"))) {
            when(repository.lockActiveFabricRacks("F2")).thenReturn(racks);
            assertThrows(IllegalArgumentException.class, () -> service.batchFabricDelist(Arrays.asList(row("F1", "R1"), row("F2", "R2")), "张三"));
        }
        verify(repository, never()).delistSelectedFabricRack(anyString(), anyString());
    }
    @Test
    void rejectsInvalidAndDuplicateRequestsBeforeReading() {
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricDelist(null, "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricDelist(Collections.emptyList(), "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricDelist(Collections.nCopies(501, row("F1", "R1")), "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricDelist(Collections.singletonList(row("F1", " ")), "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchFabricDelist(Arrays.asList(row("F1", "R1"), row("F1", "R2")), "张三"));
        verifyNoInteractions(repository);
    }
    @Test
    void laterUpdateFailureRollsBackWholeBatch() {
        when(repository.lockActiveFabricRacks("F1")).thenReturn(Collections.singletonList("R1"));
        when(repository.lockActiveFabricRacks("F2")).thenReturn(Collections.singletonList("R2"));
        when(repository.delistSelectedFabricRack("F1", "R1")).thenReturn(1);
        when(repository.delistSelectedFabricRack("F2", "R2")).thenReturn(0);
        org.springframework.transaction.PlatformTransactionManager manager = mock(org.springframework.transaction.PlatformTransactionManager.class);
        org.springframework.transaction.TransactionStatus status = new org.springframework.transaction.support.SimpleTransactionStatus();
        when(manager.getTransaction(any())).thenReturn(status);
        org.springframework.aop.framework.ProxyFactory proxy = new org.springframework.aop.framework.ProxyFactory(service);
        proxy.addAdvice(new org.springframework.transaction.interceptor.TransactionInterceptor(manager,
                new org.springframework.transaction.annotation.AnnotationTransactionAttributeSource()));
        AccessoriesService transactional = (AccessoriesService) proxy.getProxy();
        assertThrows(IllegalStateException.class, () -> transactional.batchFabricDelist(Arrays.asList(row("F1", "R1"), row("F2", "R2")), "张三"));
        verify(repository).delistSelectedFabricRack("F1", "R1");
        verify(manager).rollback(status);
        verify(manager, never()).commit(any());
    }
}
