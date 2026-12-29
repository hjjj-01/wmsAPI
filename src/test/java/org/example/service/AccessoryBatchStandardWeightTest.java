package org.example.service;

import org.example.DTO.AccessoryBatchStandardWeightRequest;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccessoryBatchStandardWeightTest {
    private AccessoriesService service;
    private AccessoriesRepository repository;
    private AccessoryBatchStandardWeightRequest request;

    @BeforeEach
    void setUp() {
        service = new AccessoriesService();
        repository = mock(AccessoriesRepository.class);
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
        request = new AccessoryBatchStandardWeightRequest();
        request.setIds(Arrays.asList(2, 1, 2));
        request.setStandardWeight(new BigDecimal("1.23456"));
        request.setStandardUser(" 李四 ");
        when(repository.lockActiveAccessoryIds(Arrays.asList(1, 2))).thenReturn(Arrays.asList(1, 2));
    }

    @Test
    void updatesOnlySelectedIdsWithEnteredPersonAndRoundedWeight() {
        assertEquals(2, service.batchUpdateStandardWeight(request));
        org.mockito.InOrder order = inOrder(repository);
        order.verify(repository).lockActiveAccessoryIds(Arrays.asList(1, 2));
        order.verify(repository).batchUpdateAccessoryStandardWeight(Arrays.asList(1, 2), new BigDecimal("1.2346"), "李四");
        verifyNoMoreInteractions(repository);
    }

    @Test
    void rejectsEntireSelectionWhenAnyRowIsMissingOrDisabled() {
        when(repository.lockActiveAccessoryIds(Arrays.asList(1, 2))).thenReturn(Collections.singletonList(1));
        assertThrows(IllegalArgumentException.class, () -> service.batchUpdateStandardWeight(request));
        verify(repository, never()).batchUpdateAccessoryStandardWeight(anyList(), any(), anyString());
    }

    @Test
    void rejectsEmptySelectionInvalidIdsMissingPersonAndInvalidWeightBeforeWriting() {
        request.setIds(Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> service.batchUpdateStandardWeight(request));
        request.setIds(Arrays.asList(1, null));
        assertThrows(IllegalArgumentException.class, () -> service.batchUpdateStandardWeight(request));
        request.setIds(Arrays.asList(1, 2));
        request.setStandardUser(" ");
        assertThrows(IllegalArgumentException.class, () -> service.batchUpdateStandardWeight(request));
        request.setStandardUser("李四");
        for (BigDecimal weight : Arrays.asList(null, BigDecimal.ZERO, new BigDecimal("-1"), new BigDecimal("0.00001"))) {
            request.setStandardWeight(weight);
            assertThrows(IllegalArgumentException.class, () -> service.batchUpdateStandardWeight(request));
        }
        verifyNoInteractions(repository);
    }

    @Test
    void unchangedValuesStillReturnSelectedCount() {
        when(repository.batchUpdateAccessoryStandardWeight(anyList(), any(), anyString())).thenReturn(0);
        assertEquals(2, service.batchUpdateStandardWeight(request));
    }

    @Test
    void doesNotSwallowDatabaseFailure() {
        when(repository.batchUpdateAccessoryStandardWeight(anyList(), any(), anyString()))
                .thenThrow(new IllegalStateException("write failed"));
        assertThrows(IllegalStateException.class, () -> service.batchUpdateStandardWeight(request));
    }
}
