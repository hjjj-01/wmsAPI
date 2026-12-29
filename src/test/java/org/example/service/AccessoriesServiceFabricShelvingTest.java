package org.example.service;

import org.example.model.Fabric;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class AccessoriesServiceFabricShelvingTest {
    private AccessoriesService service;
    private AccessoriesRepository repository;

    @BeforeEach
    void setUp() {
        service = new AccessoriesService();
        repository = mock(AccessoriesRepository.class);
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
    }

    @Test
    void changingRackUpdatesValueAndWritesMovementDifference() {
        Fabric request = request("F001", "R02", "12.5", "米");
        Fabric current = current("F001", "R01", "10", 1);
        Fabric relation = current("F001", "R01", null, 1);

        when(repository.selectFabricShelvingState(request)).thenReturn(Collections.singletonList(current));
        when(repository.existsFabricStorageCode("R02")).thenReturn(true);
        when(repository.selectFabricStorageData(request)).thenReturn(Collections.singletonList(relation));
        when(repository.updateFabricStorage(request)).thenReturn(1);
        when(repository.fabricUpdate(request)).thenReturn(1);
        when(repository.insertFabricFlow(request, "shelving")).thenReturn(1);

        assertTrue(service.fabricShelving(request));

        verify(repository).fabricUpdate(request);
        verify(repository).insertFabricFlow(request, "shelving");
        assertEquals("R01", request.getOldStorageCode());
        assertEquals("R02", request.getNewStorageCode());
        assertEquals("2.5", request.getFabricWeightDiff());
    }

    @Test
    void firstShelvingUsesZeroAsPreviousValue() {
        Fabric request = request("F001", "R01", "8", "公斤");
        Fabric current = current("F001", null, null, null);

        when(repository.selectFabricShelvingState(request)).thenReturn(Collections.singletonList(current));
        when(repository.existsFabricStorageCode("R01")).thenReturn(true);
        when(repository.selectFabricStorageData(request)).thenReturn(Collections.emptyList());
        when(repository.insertFabricStorage(request)).thenReturn(1);
        when(repository.fabricUpdate(request)).thenReturn(1);
        when(repository.insertFabricFlow(request, "shelving")).thenReturn(1);

        assertTrue(service.fabricShelving(request));

        assertEquals(null, request.getOldStorageCode());
        assertEquals("R01", request.getNewStorageCode());
        assertEquals("8", request.getFabricWeightDiff());
    }

    @Test
    void standaloneUpdateAlsoWritesDifferenceForCurrentRack() {
        Fabric request = request("F001", null, "9", "米");
        Fabric current = current("F001", "R01", "10", 1);

        when(repository.selectFabricShelvingState(request)).thenReturn(Collections.singletonList(current));
        when(repository.fabricUpdate(request)).thenReturn(1);
        when(repository.insertFabricFlow(request, "update")).thenReturn(1);

        assertTrue(service.fabricUpdate(request));

        verify(repository).insertFabricFlow(request, "update");

        assertEquals("R01", request.getOldStorageCode());
        assertEquals("R01", request.getNewStorageCode());
        assertEquals("-1", request.getFabricWeightDiff());
    }

    @Test
    void rejectsUnknownFabricOrRackBeforeUpdatingAnything() {
        Fabric request = request("UNKNOWN", "R99", "8", "米");
        when(repository.selectFabricShelvingState(request)).thenReturn(Collections.emptyList());

        assertThrows(RuntimeException.class, () -> service.fabricShelving(request));
        verify(repository).selectFabricShelvingState(request);
        verifyNoMoreInteractions(repository);
    }

    private Fabric request(String code, String rack, String weight, String unit) {
        Fabric fabric = new Fabric();
        fabric.setFabricCode(code);
        fabric.setFabricBoxCode(rack);
        fabric.setFabricWeight(weight);
        fabric.setFabricUnit(unit);
        return fabric;
    }

    private Fabric current(String code, String rack, String weight, Integer complete) {
        Fabric fabric = new Fabric();
        fabric.setFabricCode(code);
        fabric.setFabricBoxCode(rack);
        fabric.setFabricWeight(weight);
        fabric.setComplete(complete);
        return fabric;
    }
}
