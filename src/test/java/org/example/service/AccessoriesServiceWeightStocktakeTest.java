package org.example.service;

import org.example.model.Accessories;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccessoriesServiceWeightStocktakeTest {
    private AccessoriesService service;
    private AccessoriesRepository repository;
    private Accessories request;
    private Accessories inventory;

    @BeforeEach
    void setUp() {
        service = new AccessoriesService();
        repository = mock(AccessoriesRepository.class);
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
        request = new Accessories();
        request.setId(7);
        request.setStorageCode(" A01 ");
        request.setFlCode(" FL01 ");
        request.setTotalWeight(new BigDecimal("1.005"));
        request.setStandardWeight(BigDecimal.ONE);
        // 客户端提交的数量不能决定写入值。
        request.setVirtualNumber(new BigDecimal("9999"));
        inventory = new Accessories();
        inventory.setId(7);
        inventory.setStorageCode("A01");
        inventory.setFlCode("FL01");
        inventory.setStandardWeight(BigDecimal.ONE);
        inventory.setStorageNumber(new BigDecimal("20"));
        inventory.setOccupyNumber(new BigDecimal("8"));
        when(repository.existsWeightStocktakeStorage("A01")).thenReturn(true);
        when(repository.findWeightStocktakeInventory("A01", 7, "FL01", true))
                .thenReturn(Collections.singletonList(inventory));
        when(repository.updateWeightStocktakeReference(eq(inventory), any(BigDecimal.class))).thenReturn(1);
    }

    @Test
    void roundsHalfUpAndOnlyUpdatesReferenceQuantity() {
        Accessories result = service.submitWeightStocktake(request);
        assertEquals(new BigDecimal("1.01"), result.getVirtualNumber());
        assertEquals(new BigDecimal("1.005"), result.getTotalWeight());
        assertEquals(new BigDecimal("20"), result.getStorageNumber());
        assertEquals(new BigDecimal("8"), result.getOccupyNumber());
        verify(repository).updateWeightStocktakeReference(inventory, new BigDecimal("1.01"));
        verify(repository).existsWeightStocktakeStorage("A01");
        verify(repository).findWeightStocktakeInventory("A01", 7, "FL01", true);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void dividesByActualStandardWeightAndSupportsZero() {
        inventory.setStandardWeight(new BigDecimal("3"));
        request.setStandardWeight(new BigDecimal("3"));
        request.setTotalWeight(new BigDecimal("10"));
        assertEquals(new BigDecimal("3.33"), service.submitWeightStocktake(request).getVirtualNumber());
        request.setTotalWeight(BigDecimal.ZERO);
        assertEquals(new BigDecimal("0.00"), service.submitWeightStocktake(request).getVirtualNumber());
    }

    @Test
    void repeatedSameValueStillWritesToRefreshStocktakeTime() {
        inventory.setVirtualNumber(new BigDecimal("1.01"));
        assertEquals(new BigDecimal("1.01"), service.submitWeightStocktake(request).getVirtualNumber());
        verify(repository).updateWeightStocktakeReference(inventory, new BigDecimal("1.01"));
    }

    @Test
    void stocktakeDoesNotOverwriteStandardWeightOperator() {
        inventory.setVirtualNumber(new BigDecimal("1.01"));
        inventory.setStandardUser("李四");
        request.setStandardUser("张三");
        assertEquals("李四", service.submitWeightStocktake(request).getStandardUser());
        verify(repository).updateWeightStocktakeReference(inventory, new BigDecimal("1.01"));
        verify(repository).existsWeightStocktakeStorage("A01");
        verify(repository).findWeightStocktakeInventory("A01", 7, "FL01", true);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void rejectsMissingZeroOrChangedStandardWeight() {
        inventory.setStandardWeight(null);
        assertThrows(IllegalArgumentException.class, () -> service.submitWeightStocktake(request));
        inventory.setStandardWeight(BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> service.submitWeightStocktake(request));
        inventory.setStandardWeight(new BigDecimal("2"));
        assertThrows(IllegalArgumentException.class, () -> service.submitWeightStocktake(request));
        verify(repository, never()).updateWeightStocktakeReference(any(), any());
    }

    @Test
    void rejectsNegativeMissingOrOverflowingWeight() {
        request.setTotalWeight(new BigDecimal("-1"));
        assertThrows(IllegalArgumentException.class, () -> service.submitWeightStocktake(request));
        request.setTotalWeight(null);
        assertThrows(IllegalArgumentException.class, () -> service.submitWeightStocktake(request));
        request.setTotalWeight(new BigDecimal("99999999.995"));
        assertThrows(IllegalArgumentException.class, () -> service.submitWeightStocktake(request));
        verify(repository, never()).updateWeightStocktakeReference(any(), any());
        request.setTotalWeight(new BigDecimal("99999999.99"));
        assertEquals(new BigDecimal("99999999.99"), service.submitWeightStocktake(request).getVirtualNumber());
    }

    @Test
    void rejectsMovedDisabledOrMismatchedInventory() {
        when(repository.findWeightStocktakeInventory("A01", 7, "FL01", true)).thenReturn(Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> service.submitWeightStocktake(request));
        verify(repository, never()).updateWeightStocktakeReference(any(), any());
    }

    @Test
    void rejectsUnknownStorageAndAllowsAnEmptyStorage() {
        when(repository.existsWeightStocktakeStorage("A01")).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.queryWeightStocktake(request));
        when(repository.existsWeightStocktakeStorage("A01")).thenReturn(true);
        when(repository.findWeightStocktakeInventory("A01", null, null, false)).thenReturn(Collections.emptyList());
        assertTrue(service.queryWeightStocktake(request).isEmpty());
    }

    @Test
    void failsIfReferenceUpdateDoesNotAffectExactlyOneRow() {
        when(repository.updateWeightStocktakeReference(eq(inventory), any(BigDecimal.class))).thenReturn(0);
        assertThrows(IllegalStateException.class, () -> service.submitWeightStocktake(request));
    }

    @Test
    void sameSecondSameValueCanReturnZeroAffectedRows() {
        inventory.setVirtualNumber(new BigDecimal("1.01"));
        when(repository.updateWeightStocktakeReference(eq(inventory), any(BigDecimal.class))).thenReturn(0);
        assertDoesNotThrow(() -> service.submitWeightStocktake(request));
        verify(repository).updateWeightStocktakeReference(inventory, new BigDecimal("1.01"));
    }
}
