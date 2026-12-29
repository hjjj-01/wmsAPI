package org.example.service;

import org.example.model.Accessories;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccessoriesServiceStocktakePositionTest {
    private AccessoriesService service;
    private AccessoriesRepository repository;

    @BeforeEach
    void setUp() {
        service = new AccessoriesService();
        repository = mock(AccessoriesRepository.class);
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
    }

    @Test
    void acceptsAllSupportedUnits() {
        when(repository.submitStocktakePosition(anyList())).thenReturn(true);
        when(repository.updateStockTakingStuatus(anyList())).thenReturn(1);

        for (String unit : new String[]{"个", "米", "码", "斤", "套", "条", "对", "公斤"}) {
            Accessories item = stocktakeItem(unit);
            assertTrue(service.submitStocktakePosition(Collections.singletonList(item)));
        }

        verify(repository, times(8)).updateStockTakingStuatus(anyList());
        verify(repository, times(8)).submitStocktakePosition(anyList());
    }

    @Test
    void disabledAccessoryCannotAdjustInventoryOrCompleteStocktake() {
        Accessories item = stocktakeItem("个");
        item.setTransactionType("STOCKTAKE-STORAGE");
        doThrow(new IllegalArgumentException("辅料已停用")).when(repository)
                .requireActiveAccessories(Collections.singletonList(item.getFlCode()));

        assertThrows(IllegalArgumentException.class, () -> service.accessoriesShelving(item));
        assertThrows(IllegalArgumentException.class, () -> service.accessoriesDelist(item));
        assertThrows(IllegalArgumentException.class, () -> service.submitStocktakePosition(Collections.singletonList(item)));
        verify(repository, times(3)).requireActiveAccessories(Collections.singletonList(item.getFlCode()));
        verify(repository, never()).updateStockTakingStuatus(anyList());
        verify(repository, never()).submitStocktakePosition(anyList());
    }

    @Test
    void disabledAccessoryCannotBeShelvedWithoutStocktakeType() {
        Accessories item = stocktakeItem("个");
        doThrow(new IllegalArgumentException("辅料已停用")).when(repository)
                .requireActiveAccessories(Collections.singletonList(item.getFlCode()));

        assertThrows(IllegalArgumentException.class, () -> service.accessoriesShelving(item));
        verify(repository).requireActiveAccessories(Collections.singletonList(item.getFlCode()));
        org.mockito.Mockito.verifyNoMoreInteractions(repository);
    }

    @Test
    void rejectsUnsupportedUnitBeforeUpdatingTask() {
        assertThrows(IllegalArgumentException.class,
                () -> service.submitStocktakePosition(Collections.singletonList(stocktakeItem("千克"))));

        verifyNoInteractions(repository);
    }

    private Accessories stocktakeItem(String unit) {
        Accessories item = new Accessories();
        item.setId(7);
        item.setStorageCode("A01");
        item.setFlCode("FL0001");
        item.setFlUnit(unit);
        return item;
    }
}
