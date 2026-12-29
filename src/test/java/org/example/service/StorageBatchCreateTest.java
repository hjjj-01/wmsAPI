package org.example.service;

import org.example.model.Storage;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StorageBatchCreateTest {
    AccessoriesRepository repository;
    AccessoriesService service;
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
    Storage row(String code) {
        Storage s = new Storage(); s.setStorageCode(code); s.setStorageType(" 货架 ");
        s.setBelongType("辅料"); s.setPosition("A区"); s.setCreateOperator("伪造姓名"); return s;
    }
    @Test void normalizesAndUsesServerOperatorAndTime() {
        when(repository.addStorage(any())).thenReturn(true);
        List<Storage> rows = Arrays.asList(row(" R2 "), row(" R1 "));
        assertEquals(2, service.batchAddStorage(rows, "张三"));
        org.mockito.InOrder order = inOrder(repository);
        for (String code : Arrays.asList("R1", "R2")) {
            order.verify(repository).lockStorageCodeExists(code);
            order.verify(repository).addStorage(argThat(r -> code.equals(r.getStorageCode())
                    && "货架".equals(r.getStorageType()) && "张三".equals(r.getCreateOperator()) && r.getCreateTime() != null));
        }
        verify(manager).commit(any());
    }
    @Test void validatesWholeBatchBeforeWrites() {
        Storage invalid = row("R2"); invalid.setPosition(" ");
        assertThrows(IllegalArgumentException.class, () -> service.batchAddStorage(Arrays.asList(row("R1"), invalid), "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchAddStorage(Arrays.asList(row("R1"), row(" r1 ")), "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchAddStorage(Collections.nCopies(501, row("R1")), "张三"));
        assertThrows(IllegalArgumentException.class, () -> service.batchAddStorage(Collections.emptyList(), "张三"));
        verifyNoInteractions(repository);
    }
    @Test void existingCodeRollsBackEarlierInsert() {
        when(repository.addStorage(any())).thenReturn(true);
        when(repository.lockStorageCodeExists("R2")).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.batchAddStorage(Arrays.asList(row("R1"), row("R2")), "张三"));
        verify(repository, times(1)).addStorage(any());
        verify(manager).rollback(any());
        verify(manager, never()).commit(any());
    }
    @Test void insertionFailureRollsBackBatch() {
        when(repository.addStorage(any())).thenReturn(true, false);
        assertThrows(IllegalStateException.class, () -> service.batchAddStorage(Arrays.asList(row("R1"), row("R2")), "张三"));
        verify(manager).rollback(any());
        verify(manager, never()).commit(any());
    }
}
