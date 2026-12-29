package org.example.service;

import org.example.model.Fabric;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Collections;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccessoriesServiceFabricStocktakeTest {
    private AccessoriesService service;
    private AccessoriesRepository repository;

    @BeforeEach
    void setUp() {
        service = new AccessoriesService();
        repository = mock(AccessoriesRepository.class);
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
    }

    private Fabric request(String weight, String date) {
        Fabric row = new Fabric();
        row.setFabricCode(" F001 ");
        row.setFabricBoxCode(" R001 ");
        row.setFabricWeight(weight);
        row.setInstockTime(date);
        return row;
    }

    @Test
    void savesZeroAndManualProductionDateForCurrentRack() {
        Fabric row = request("0.00", "2024-02-29");
        Fabric current = new Fabric();
        current.setFabricWeight("12.5");
        when(repository.selectFabricStocktakeRows("R001", "F001", true))
                .thenReturn(Collections.singletonList(current));
        when(repository.updateFabricStocktake(row)).thenReturn(1);
        service.saveFabricStocktake(row);
        assertEquals("0", row.getStocktakeNumber());
        assertEquals("0.00", row.getFabricWeight());
        assertEquals("2024-02-29", row.getInstockTime());
        assertNull(row.getFabricWeightDiff());
        assertNotNull(row.getStocktakeTime());
        verify(repository).updateFabricStocktake(row);
        verifyNoMoreInteractionsAfterSave();
    }

    private void verifyNoMoreInteractionsAfterSave() {
        verify(repository).selectFabricStocktakeRows("R001", "F001", true);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void rejectsMovedOrDelistedFabricWithoutWriting() {
        when(repository.selectFabricStocktakeRows("R001", "F001", true)).thenReturn(Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> service.saveFabricStocktake(request("12.5", "2026-11-14")));
        verify(repository, never()).updateFabricStocktake(any());
    }

    @Test
    void usesStocktakeNumberAndServerTimeWithoutChangingFabricWeight() {
        Fabric row = request("999", null);
        row.setStocktakeNumber("8.50");
        row.setStocktakeTime("2000-01-01 00:00:00");
        Fabric current = new Fabric();
        current.setFabricWeight("10");
        when(repository.selectFabricStocktakeRows("R001", "F001", true))
                .thenReturn(Collections.singletonList(current));
        when(repository.updateFabricStocktake(row)).thenAnswer(invocation -> {
            assertEquals("8.5", row.getStocktakeNumber());
            assertNotNull(row.getStocktakeTime());
            assertNotEquals("2000-01-01 00:00:00", row.getStocktakeTime());
            return 1;
        });
        service.saveFabricStocktake(row);
        assertEquals("999", row.getFabricWeight());
        assertEquals("10", current.getFabricWeight());
        assertNull(row.getFabricWeightDiff());
        verify(repository).updateFabricStocktake(row);
        verifyNoMoreInteractionsAfterSave();
    }

    @Test
    void rejectsInvalidNumbersAndDatesBeforeDatabaseAccess() {
        for (String weight : new String[]{null, "", "-1", "NaN", "Infinity", "1e3", "1.2.3"}) {
            assertThrows(IllegalArgumentException.class, () -> service.saveFabricStocktake(request(weight, "2026-11-14")));
        }
        for (String date : new String[]{"2026-02-29", "2026-13-01", "2026-11-14 00:00:00", "0000-01-01"}) {
            assertThrows(IllegalArgumentException.class, () -> service.saveFabricStocktake(request("12.5", date)));
        }
        verifyNoInteractions(repository);
    }

    @Test
    void acceptsMissingEmptyAndWhitespaceDateWithoutWritingFlow() {
        when(repository.selectFabricStocktakeRows("R001", "F001", true))
                .thenReturn(Collections.singletonList(new Fabric()));
        when(repository.updateFabricStocktake(any())).thenReturn(1);
        for (String date : new String[]{null, "", "   "}) {
            Fabric row = request("12.5", date);
            assertDoesNotThrow(() -> service.saveFabricStocktake(row));
            assertNull(row.getInstockTime());
            verify(repository).updateFabricStocktake(row);
        }
        verify(repository, times(3)).selectFabricStocktakeRows("R001", "F001", true);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void allowsUnchangedValueButRejectsLocationChangeDuringSave() {
        Fabric row = request("12.5", "2026-11-14");
        Fabric current = new Fabric();
        current.setFabricWeight("12.5");
        when(repository.selectFabricStocktakeRows("R001", "F001", true))
                .thenReturn(Collections.singletonList(current));
        assertDoesNotThrow(() -> service.saveFabricStocktake(row));
        assertNull(row.getFabricWeightDiff());
        when(repository.selectFabricStocktakeRows("R001", "F001", true))
                .thenReturn(Collections.singletonList(new Fabric()), Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> service.saveFabricStocktake(row));
        verify(repository, times(4)).selectFabricStocktakeRows("R001", "F001", true);
        verify(repository, times(2)).updateFabricStocktake(row);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void rollsBackStocktakeTransactionWhenMultipleRowsAreUpdated() {
        Fabric row = request("12.5", "2026-11-14");
        when(repository.selectFabricStocktakeRows("R001", "F001", true))
                .thenReturn(Collections.singletonList(new Fabric()));
        when(repository.updateFabricStocktake(row)).thenReturn(2);
        org.springframework.transaction.PlatformTransactionManager manager =
                mock(org.springframework.transaction.PlatformTransactionManager.class);
        org.springframework.transaction.TransactionStatus status =
                new org.springframework.transaction.support.SimpleTransactionStatus();
        when(manager.getTransaction(any())).thenReturn(status);
        org.springframework.aop.framework.ProxyFactory factory = new org.springframework.aop.framework.ProxyFactory(service);
        factory.addAdvice(new org.springframework.transaction.interceptor.TransactionInterceptor(manager,
                new org.springframework.transaction.annotation.AnnotationTransactionAttributeSource()));
        AccessoriesService transactional = (AccessoriesService) factory.getProxy();
        assertThrows(IllegalStateException.class, () -> transactional.saveFabricStocktake(row));
        verify(repository).updateFabricStocktake(row);
        verify(manager).rollback(status);
        verify(manager, never()).commit(any());
    }
}
