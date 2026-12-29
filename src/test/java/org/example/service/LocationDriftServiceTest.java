package org.example.service;

import org.example.DTO.LocationDriftRequest;
import org.example.repository.LocationDriftRepository;
import org.example.repository.LocationDriftRepository.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class LocationDriftServiceTest {
    private final LocationDriftRepository repository = mock(LocationDriftRepository.class);
    private final PermissionService permissions = mock(PermissionService.class);
    private final LocationDriftService service = new LocationDriftService(repository, permissions);

    @BeforeEach
    void setUp() {
        when(repository.findStorage(eq("DJ-01"), anyBoolean())).thenReturn("DJ-01");
        when(repository.batch(anyString())).thenReturn(Collections.emptyList());
        when(permissions.findDisplayNameByUsername("tester")).thenReturn("核验人");
    }

    @Test
    void loadingAnAlreadyCheckedLocationStartsIndependentBatchesWithoutWriting() {
        when(repository.inventory("DJ-01")).thenReturn(Collections.singletonList(material("FL001", "5")));
        when(repository.previousChecks("DJ-01")).thenReturn(Collections.singletonMap("previousCount", 2));
        LocationDriftRequest request = request();

        Map<String, Object> first = service.load(request);
        Map<String, Object> second = service.load(request);

        assertNotEquals(first.get("batchId"), second.get("batchId"));
        assertEquals(2, first.get("previousCount"));
        verify(repository, never()).save(anyString(), anyString(), anyString(), anyString(), anyList());
    }

    @Test
    void unknownLocationIsRejectedBeforeLookingUpInventory() {
        LocationDriftRequest request = request();
        request.storageCode = "INVALID";
        assertThrows(IllegalArgumentException.class, () -> service.load(request));
        verify(repository, never()).inventory(anyString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void submitsPresentMissingAndExtraInOneBatchWithServerValues() {
        when(repository.inventory("DJ-01")).thenReturn(Arrays.asList(material("FL001", "5"), material("FL002", "3")));
        when(repository.material("FL003")).thenReturn(material("FL003", "0"));
        LocationDriftRequest request = request(decision("FL001", "PRESENT"), decision("FL002", "MISSING"), decision("FL003", "EXTRA"));

        service.submit(request, "tester");

        ArgumentCaptor<List<Material>> captor = ArgumentCaptor.forClass(List.class);
        verify(repository).save(eq(request.batchId), eq("DJ-01"), eq("tester"), eq("核验人"), captor.capture());
        List<Material> results = captor.getValue();
        assertEquals(3, results.size());
        assertEquals("PRESENT", results.get(0).status);
        assertEquals(new BigDecimal("5"), results.get(0).expectedNumber);
        assertEquals("MISSING", results.get(1).status);
        assertEquals("EXTRA", results.get(2).status);
        assertEquals(BigDecimal.ZERO, results.get(2).expectedNumber);
    }

    @Test
    void incompleteSnapshotAndInvalidExtraCannotBeSaved() {
        when(repository.inventory("DJ-01")).thenReturn(Arrays.asList(material("FL001", "5"), material("FL002", "3")));
        assertThrows(IllegalArgumentException.class, () -> service.submit(request(decision("FL001", "PRESENT")), "tester"));
        assertThrows(IllegalArgumentException.class, () -> service.submit(request(decision("FL001", "EXTRA")), "tester"));
        assertThrows(IllegalArgumentException.class, () -> service.submit(request(decision("FL003", "EXTRA")), "tester"));
        verify(repository, never()).save(anyString(), anyString(), anyString(), anyString(), anyList());
    }

    @Test
    @SuppressWarnings("unchecked")
    void emptyLocationPersistsAnExplicitCompletedRecord() {
        when(repository.inventory("DJ-01")).thenReturn(Collections.emptyList());
        LocationDriftRequest request = request();
        service.submit(request, "tester");

        ArgumentCaptor<List<Material>> captor = ArgumentCaptor.forClass(List.class);
        verify(repository).save(eq(request.batchId), eq("DJ-01"), eq("tester"), eq("核验人"), captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("EMPTY", captor.getValue().get(0).status);
        assertEquals("", captor.getValue().get(0).flCode);
    }

    @Test
    void retryOfSameBatchDoesNotInsertAgainAndDifferentResultIsRejected() {
        LocationDriftRequest request = request(decision("FL001", "PRESENT"));
        Map<String, Object> saved = new HashMap<>();
        saved.put("storage_code", "DJ-01");
        saved.put("operator_account", "tester");
        saved.put("fl_code", "FL001");
        saved.put("check_status", "PRESENT");
        when(repository.batch(request.batchId)).thenReturn(Collections.singletonList(saved));

        assertEquals(true, service.submit(request, "tester").get("alreadySaved"));
        request.items.get(0).status = "MISSING";
        assertThrows(IllegalArgumentException.class, () -> service.submit(request, "tester"));
        verify(repository, never()).save(anyString(), anyString(), anyString(), anyString(), anyList());
    }

    @Test
    void unavailableAccessoryCannotBeLookedUpOrSubmittedFromAnOldList() {
        LocationDriftRequest request = request(decision("FL001", "PRESENT"));
        request.flCode = "FL001";
        assertThrows(IllegalArgumentException.class, () -> service.lookup(request));
        assertThrows(IllegalArgumentException.class, () -> service.submit(request, "tester"));
        request.items.get(0).status = "EXTRA";
        assertThrows(IllegalArgumentException.class, () -> service.submit(request, "tester"));
        verify(repository, never()).save(anyString(), anyString(), anyString(), anyString(), anyList());
    }

    @Test
    void duplicateCodesAreRejectedEvenWhenCaseDiffers() {
        when(repository.inventory("DJ-01")).thenReturn(Collections.singletonList(material("FL001", "5")));
        LocationDriftRequest request = request(decision("FL001", "PRESENT"), decision("fl001", "MISSING"));
        assertThrows(IllegalArgumentException.class, () -> service.submit(request, "tester"));
        verify(repository, never()).save(anyString(), anyString(), anyString(), anyString(), anyList());
    }

    private LocationDriftRequest request(LocationDriftRequest.Item... items) {
        LocationDriftRequest request = new LocationDriftRequest();
        request.storageCode = "DJ-01";
        request.batchId = UUID.randomUUID().toString();
        request.items = Arrays.asList(items);
        return request;
    }

    private LocationDriftRequest.Item decision(String code, String status) {
        LocationDriftRequest.Item item = new LocationDriftRequest.Item();
        item.flCode = code;
        item.status = status;
        return item;
    }

    private Material material(String code, String number) {
        Material item = new Material();
        item.flCode = code;
        item.flAllName = "测试辅料";
        item.flUnit = "个";
        item.expectedNumber = new BigDecimal(number);
        return item;
    }
}
