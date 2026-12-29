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

class FabricLifecycleFlowTest {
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

    private Fabric input() {
        Fabric f = new Fabric();
        f.setFabricCode("F1"); f.setFabricWeight("12.50"); f.setCreateOperator("张三");
        f.setOldStorageCode("伪造库位"); f.setNewStorageCode("伪造库位");
        f.setCreateTime("2000-01-01 00:00:00");
        return f;
    }

    @Test
    void delistUsesLockedRackAndZeroDelta() {
        when(repository.lockActiveFabricRacks("F1")).thenReturn(Collections.singletonList("R1"));
        when(repository.delistSelectedFabricRack("F1", "R1")).thenReturn(1);
        when(repository.insertFabricFlow(any(Fabric.class), eq("delist"))).thenReturn(1);
        assertTrue(service.fabricDelist(input()));
        verify(repository).insertFabricFlow(argThat(f -> "F1".equals(f.getFabricCode())
                && "R1".equals(f.getOldStorageCode()) && f.getNewStorageCode() == null
                && "0".equals(f.getFabricWeightDiff()) && "张三".equals(f.getCreateOperator())
                && !"2000-01-01 00:00:00".equals(f.getCreateTime())), eq("delist"));
        verify(repository, never()).fabricUpdate(any());
        verify(manager).commit(status);
    }

    @Test
    void absentOrDuplicateActiveRackRejectsWithoutWrites() {
        for (List<String> racks : Arrays.asList(Collections.<String>emptyList(), Arrays.asList("R1", "R2"))) {
            when(repository.lockActiveFabricRacks("F1")).thenReturn(racks);
            assertThrows(IllegalArgumentException.class, () -> service.fabricDelist(input()));
        }
        verify(repository, never()).delistSelectedFabricRack(anyString(), anyString());
        verify(repository, never()).insertFabricFlow(any(Fabric.class), anyString());
    }

    @Test
    void creationUsesGeneratedCodeInitialQuantityAndEmptyLocations() {
        when(repository.searchFabricCode(any())).thenReturn("NEW1");
        when(repository.insertFabricFlow(any(Fabric.class), eq("create"))).thenReturn(1);
        Fabric f = input();
        assertEquals("NEW1", service.searchFabricCode(f));
        verify(repository).insertFabricFlow(argThat(flow -> "NEW1".equals(flow.getFabricCode())
                && flow.getOldStorageCode() == null && flow.getNewStorageCode() == null
                && "12.5".equals(flow.getFabricWeightDiff()) && "张三".equals(flow.getCreateOperator())
                && !"2000-01-01 00:00:00".equals(flow.getCreateTime())), eq("create"));
        verify(manager).commit(status);
    }

    @Test
    void creationRollsBackWhenFlowFails() {
        when(repository.searchFabricCode(any())).thenReturn("NEW1");
        assertThrows(IllegalStateException.class, () -> service.searchFabricCode(input()));
        verify(manager).rollback(status);
        verify(manager, never()).commit(any());
    }

    @Test
    void singleDelistRollsBackWhenFlowFails() {
        when(repository.lockActiveFabricRacks("F1")).thenReturn(Collections.singletonList("R1"));
        when(repository.delistSelectedFabricRack("F1", "R1")).thenReturn(1);
        assertThrows(IllegalStateException.class, () -> service.fabricDelist(input()));
        verify(manager).rollback(status);
        verify(manager, never()).commit(any());
    }

    @Test
    void batchRollsBackWhenSecondFlowFails() {
        when(repository.lockActiveFabricRacks("F1")).thenReturn(Collections.singletonList("R1"));
        when(repository.lockActiveFabricRacks("F2")).thenReturn(Collections.singletonList("R2"));
        when(repository.delistSelectedFabricRack(anyString(), anyString())).thenReturn(1);
        when(repository.insertFabricFlow(any(Fabric.class), eq("delist"))).thenReturn(1, 0);
        Fabric first = input(); first.setFabricBoxCode("R1");
        Fabric second = input(); second.setFabricCode("F2"); second.setFabricBoxCode("R2");
        assertThrows(IllegalStateException.class, () -> service.batchFabricDelist(Arrays.asList(first, second), "张三"));
        verify(repository).delistSelectedFabricRack("F2", "R2");
        verify(manager).rollback(status);
        verify(manager, never()).commit(any());
    }
}
