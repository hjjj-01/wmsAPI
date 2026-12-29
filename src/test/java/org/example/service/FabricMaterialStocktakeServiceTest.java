package org.example.service;

import org.example.DTO.FabricMaterialStocktakeRequest;
import org.example.repository.FabricLocationStocktakeRepository;
import org.example.repository.FabricLocationStocktakeRepository.State;
import org.example.repository.FabricMaterialStocktakeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FabricMaterialStocktakeServiceTest {
    private FabricMaterialStocktakeRepository repo;
    private FabricLocationStocktakeRepository inventory;
    private FabricMaterialStocktakeService service;
    private FabricMaterialStocktakeRequest request;
    private Map<String, Object> task;
    private State state;

    @BeforeEach
    void setup() {
        repo = mock(FabricMaterialStocktakeRepository.class);
        inventory = mock(FabricLocationStocktakeRepository.class);
        service = new FabricMaterialStocktakeService(repo, inventory);
        request = new FabricMaterialStocktakeRequest();
        request.taskId = 1L;
        request.revision = 0;
        request.fabricCode = "F1";
        Map<String, Object> user = new HashMap<>();
        user.put("user_id", 7);
        user.put("nick_name", "Tester");
        user.put("user_name", "u7");
        when(inventory.user("u7")).thenReturn(user);
        task = new HashMap<>();
        task.put("id", 1L);
        task.put("user_id", 7);
        task.put("fabric_name", "Fabric A");
        task.put("status", "scanning");
        task.put("revision", 0);
        when(repo.task(1L, true)).thenReturn(task);
        when(repo.task(1L, false)).thenReturn(task);
        state = new State();
        state.known = true;
        state.signature = "v1";
        state.name = "Fabric A";
        state.box = "R1";
        state.unit = "米";
        state.weight = new BigDecimal("10.50");
        when(inventory.state(anyString())).thenReturn(state);
        when(repo.currentCodes("Fabric A")).thenReturn(Collections.singletonList("F1"));
        when(repo.isCurrent("Fabric A", "F1")).thenReturn(true);
    }

    private Map<String, Object> item(String code, boolean scanned, BigDecimal weight) {
        Map<String, Object> item = new HashMap<>();
        item.put("fabric_code", code);
        item.put("baseline_state", "v1");
        item.put("expected", 1);
        item.put("scanned", scanned ? 1 : 0);
        item.put("known_code", 1);
        item.put("measured_weight", weight);
        return item;
    }

    @SafeVarargs
    private final void items(Map<String, Object>... rows) {
        when(repo.items(1L)).thenAnswer(invocation -> {
            List<Map<String, Object>> copied = new ArrayList<>();
            for (Map<String, Object> row : rows) copied.add(new HashMap<>(row));
            return copied;
        });
    }

    @Test
    void batchAssignUsesDistinctNamesAndAuthenticatedActor() {
        request.fabricNames = Arrays.asList("Fabric A", "Fabric B", "fabric a");
        request.userId = 8;
        when(inventory.assignee(8)).thenReturn("Assignee");
        assertEquals(2, service.assign(request, "u7"));
        verify(repo).create("Fabric A", 8, "Assignee", "Tester(u7)");
        verify(repo).create("Fabric B", 8, "Assignee", "Tester(u7)");
    }

    @Test
    void startCapturesOnlyCurrentStoredCodesAcrossRacks() {
        task.put("status", "assigned");
        when(repo.currentCodes("Fabric A")).thenReturn(Arrays.asList("F1", "F2", "F1"));
        service.act("start", request, "u7");
        verify(repo).addItem(1L, "F1", true, state);
        verify(repo).addItem(1L, "F2", true, state);
        verify(repo).stage(1L, "scanning", "Tester(u7)");
    }

    @Test
    void rejectsBarcodeOutsideAssignedMaterialAndStorage() {
        request.fabricCode = "OTHER";
        assertThrows(IllegalArgumentException.class, () -> service.act("scan", request, "u7"));
        verify(repo, never()).scan(anyLong(), anyString(), anyBoolean(), anyString());
        verify(repo, never()).addItem(anyLong(), anyString(), anyBoolean(), any());
    }

    @Test
    void staleOrAnotherUserCannotMutateTask() {
        task.put("revision", 2);
        assertThrows(IllegalArgumentException.class, () -> service.act("scan", request, "u7"));
        task.put("revision", 0);
        task.put("user_id", 8);
        assertThrows(IllegalArgumentException.class, () -> service.act("scan", request, "u7"));
        verify(repo, never()).scan(anyLong(), anyString(), anyBoolean(), anyString());
    }

    @Test
    void missingMustBeConfirmedWithoutUpdatingInventory() {
        items(item("F1", false, null));
        assertThrows(IllegalArgumentException.class, () -> service.act("finish", request, "u7"));
        verify(repo, never()).confirmMissing(anyLong());
        verify(repo, never()).stage(anyLong(), anyString(), anyString());
        request.confirmMissing = true;
        service.act("finish", request, "u7");
        verify(repo).confirmMissing(1L);
        verify(repo).stage(1L, "completed", "Tester(u7)");
        verify(repo, never()).applyWeight(anyLong(), anyMap(), any(), anyString());
    }

    @Test
    void newlyShelvedCodeReturnsTaskToScanningBeforeFinish() {
        items(item("F1", true, BigDecimal.ONE));
        when(repo.currentCodes("Fabric A")).thenReturn(Arrays.asList("F1", "F2"));
        service.act("finish", request, "u7");
        verify(repo).addItem(1L, "F2", true, state);
        verify(repo).stage(1L, "scanning", "Tester(u7)");
        verify(repo, never()).applyWeight(anyLong(), anyMap(), any(), anyString());
    }

    @Test
    void changedInventoryClearsDraftAndReturnsToScanning() {
        state.signature = "v2";
        items(item("F1", true, BigDecimal.ONE));
        service.act("finish", request, "u7");
        verify(repo).invalidate(1L, "F1", state);
        verify(repo).stage(1L, "scanning", "Tester(u7)");
        verify(repo, never()).applyWeight(anyLong(), anyMap(), any(), anyString());
    }

    @Test
    void meterQuantityUsesDatabasePrecisionAndIsSavedAsDraft() {
        items(item("F1", true, null));
        request.weight = new BigDecimal("1.234");
        assertThrows(IllegalArgumentException.class, () -> service.act("weigh", request, "u7"));
        request.weight = new BigDecimal("1.23");
        service.act("weigh", request, "u7");
        verify(repo).weigh(1L, "F1", request.weight, "Tester(u7)");
        verify(repo).stage(1L, "scanning", "Tester(u7)");
        verify(repo, never()).applyWeight(anyLong(), anyMap(), any(), anyString());
    }

    @Test
    void finishOnlyWritesMeasuredCodesAndRetryDoesNotApplyAgain() {
        items(item("F1", true, BigDecimal.ZERO), item("F2", false, null));
        request.confirmMissing = true;
        service.act("finish", request, "u7");
        verify(repo).applyWeight(eq(1L), argThat(row -> "F1".equals(row.get("fabric_code"))), eq(state), eq("Tester(u7)"));
        verify(repo).stage(1L, "completed", "Tester(u7)");
        task.put("status", "completed");
        service.act("finish", request, "u7");
        verify(repo, times(1)).applyWeight(anyLong(), anyMap(), any(), anyString());
    }

    @Test
    void scanWeighAndScanAgainCanAllBePerformedDuringOneStage() {
        items(item("F1", false, null), item("F2", false, null));
        service.act("scan", request, "u7");
        verify(repo).scan(1L, "F1", false, "Tester(u7)");
        items(item("F1", true, null), item("F2", false, null));
        request.weight = new BigDecimal("12.34");
        service.act("weigh", request, "u7");
        verify(repo).weigh(1L, "F1", request.weight, "Tester(u7)");
        request.fabricCode = "F2";
        when(repo.isCurrent("Fabric A", "F2")).thenReturn(true);
        items(item("F1", true, request.weight), item("F2", false, null));
        service.act("scan", request, "u7");
        verify(repo).scan(1L, "F2", false, "Tester(u7)");
        verify(repo, times(3)).stage(1L, "scanning", "Tester(u7)");
        verify(repo, never()).applyWeight(anyLong(), anyMap(), any(), anyString());
    }

    @Test
    void cannotWeighUnscannedCodeOrAssignedTask() {
        items(item("F1", false, null));
        request.weight = BigDecimal.ONE;
        assertThrows(IllegalArgumentException.class, () -> service.act("weigh", request, "u7"));
        task.put("status", "assigned");
        assertThrows(IllegalArgumentException.class, () -> service.act("weigh", request, "u7"));
        assertThrows(IllegalArgumentException.class, () -> service.act("finish", request, "u7"));
        verify(repo, never()).weigh(anyLong(), anyString(), any(), anyString());
    }

    @Test
    void legacySecondRoundCanKeepDraftsAndScanAgain() {
        task.put("status", "weighing");
        items(item("F1", true, BigDecimal.ONE), item("F2", false, null));
        request.fabricCode = "F2";
        when(repo.isCurrent("Fabric A", "F2")).thenReturn(true);
        service.act("scan", request, "u7");
        verify(repo).scan(1L, "F2", false, "Tester(u7)");
        verify(repo).stage(1L, "scanning", "Tester(u7)");
        verify(repo, never()).invalidate(anyLong(), anyString(), any());
    }

    @Test
    void legacySecondRoundWithPreviouslyConfirmedMissingCanFinish() {
        task.put("status", "weighing");
        Map<String, Object> missing = item("F1", false, null);
        missing.put("missing_confirmed", 1);
        items(missing);
        service.act("finish", request, "u7");
        verify(repo).stage(1L, "completed", "Tester(u7)");
        verify(repo, never()).applyWeight(anyLong(), anyMap(), any(), anyString());
    }

    @Test
    void completedDetailExportChecksLoginAndKeepsLatestTaskDetails() {
        Map<String, Object> first = item("F1", true, BigDecimal.ONE);
        first.put("task_id", "2");
        Map<String, Object> second = item("F2", true, BigDecimal.TEN);
        second.put("task_id", "2");
        List<Map<String, Object>> details = Arrays.asList(first, second);
        when(repo.completedDetails()).thenReturn(details);
        assertEquals(details, service.exportCompletedDetails("u7"));
        verify(inventory).user("u7");
        verify(repo).completedDetails();
        when(inventory.user("invalid")).thenThrow(new IllegalArgumentException("登录用户不存在"));
        assertThrows(IllegalArgumentException.class, () -> service.exportCompletedDetails("invalid"));
        verify(repo, times(1)).completedDetails();
    }
}
