package org.example.service;

import org.example.DTO.FabricInfoChangeRequest;
import org.example.DTO.FabricInfoChangeRequest.BatchEdit;
import org.example.DTO.FabricInfoChangeRequest.Details;
import org.example.DTO.FabricInfoChangeRequest.SelectedFabric;
import org.example.repository.FabricInfoChangeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FabricInfoChangeServiceTest {
    private final FabricInfoChangeRepository repository = mock(FabricInfoChangeRepository.class);
    private final PermissionService permissions = mock(PermissionService.class);
    private final FabricInfoChangeService service = new FabricInfoChangeService(repository, permissions);
    private final Map<String, Object> current = new HashMap<>();
    private final Map<String, Object> approval = new HashMap<>();
    private final FabricInfoChangeRequest request = new FabricInfoChangeRequest();

    @BeforeEach
    void setup() {
        current.put("fabric_id", 4);
        current.put("fabric_code", "FA001");
        current.put("fabric_name", "棉盖丝");
        current.put("fabric_color", null);
        current.put("fabric_width", "175*250");
        approval.put("fabric_id", 4);
        approval.put("fabric_code", "FA001");
        approval.put("status", "PENDING");
        approval.put("old_name", "棉盖丝");
        approval.put("old_width", "175*250");
        approval.put("new_name", "棉盖丝");
        approval.put("new_color", "正红");
        approval.put("new_width", "175*260");
        request.id = 12L;
        request.fabricId = 4;
        request.fabricCode = "FA001";
        request.status = "APPROVED";
        request.original = details(null, "175*250");
        request.proposed = details(" 正红 ", "175*260");
        when(repository.activeMaterial("FA001", false)).thenReturn(current);
        when(repository.activeMaterial("FA001", true)).thenReturn(current);
        when(repository.lockRequest(12L)).thenReturn(approval);
        when(permissions.findDisplayNameByUsername("tester")).thenReturn("审核人");
    }

    @Test
    void submissionOnlyWritesRequestAndPreservesWidthSeparator() {
        service.submit(request, "tester");
        verify(repository).create(eq(current), argThat(d -> "正红".equals(d.fabricColor) &&
                "175*260".equals(d.fabricWidth)), eq("tester"), eq("审核人"));
        verify(repository, never()).updateMaterial(anyMap(), any());
    }

    @Test
    void reviewWritesApprovedFieldsOnce() {
        service.review(request, "tester");
        approval.put("status", "APPROVED");
        service.review(request, "tester");
        verify(repository).updateMaterial(eq(current), argThat(d -> "175*260".equals(d.fabricWidth)));
        verify(repository).review(12L, "APPROVED", "tester", "审核人");
    }

    @Test
    void directEditMakesEarlierApprovalStale() {
        assertEquals("175*260", service.edit(request).get("fabric_width"));
        assertThrows(IllegalArgumentException.class, () -> service.review(request, "tester"));
        request.status = "REJECTED";
        service.review(request, "tester");
        verify(repository).review(12L, "REJECTED", "tester", "审核人");
        verify(repository, times(1)).updateMaterial(anyMap(), any());
    }

    @Test
    void duplicatePendingRequestIsRejected() {
        doThrow(new DuplicateKeyException("pending")).when(repository)
                .create(anyMap(), any(), anyString(), anyString());
        assertThrows(IllegalArgumentException.class, () -> service.submit(request, "tester"));
        verify(repository, never()).updateMaterial(anyMap(), any());
    }

    @Test
    void batchEditPreservesEachColorWhenOnlyWidthIsSelected() {
        BatchEdit batch = batchEditWithSecondColor();
        batch.proposed = new Details();
        batch.proposed.fabricWidth = "175*260";

        assertEquals(2, service.batchEdit(batch).size());
        assertNull(current.get("fabric_color"));
        assertEquals("175*260", current.get("fabric_width"));
        verify(repository).updateMaterial(anyMap(), argThat(change ->
                "正红".equals(change.fabricColor) && "175*260".equals(change.fabricWidth)));
    }

    @Test
    void batchEditRejectsDifferentNamesOrWidthsBeforeAnyWrite() {
        BatchEdit batch = batchEditWithSecondColor();
        batch.proposed = new Details();
        batch.proposed.fabricColor = "深灰";
        Map<String, Object> second = repository.lockActiveMaterials(Arrays.asList(4, 5)).get(1);

        second.put("fabric_name", "另一种面料");
        assertThrows(IllegalArgumentException.class, () -> service.batchEdit(batch));
        second.put("fabric_name", current.get("fabric_name"));
        second.put("fabric_width", "155*250");
        assertThrows(IllegalArgumentException.class, () -> service.batchEdit(batch));
        verify(repository, never()).updateMaterial(anyMap(), any());
    }

    @Test
    void batchEditRejectsStaleSelectionBeforeAnyWrite() {
        BatchEdit batch = batchEditWithSecondColor();
        batch.proposed = new Details();
        batch.proposed.fabricColor = "深灰";
        batch.materials.get(1).original.fabricColor = "旧颜色";

        assertThrows(IllegalArgumentException.class, () -> service.batchEdit(batch));
        verify(repository, never()).updateMaterial(anyMap(), any());
    }

    @Test
    void batchCanClearColorAndSkipAlreadyMatchingRows() {
        BatchEdit batch = batchEditWithSecondColor();
        batch.proposed = new Details();
        batch.proposed.fabricColor = "";

        assertEquals(5, service.batchEdit(batch).get(0).get("fabric_id"));
        verify(repository).updateMaterial(argThat(material -> Integer.valueOf(5).equals(material.get("fabric_id"))),
                argThat(change -> change.fabricColor == null && "175*250".equals(change.fabricWidth)));
        verify(repository, never()).updateMaterial(eq(current), any());
    }

    private BatchEdit batchEditWithSecondColor() {
        SelectedFabric first = new SelectedFabric();
        first.fabricId = 4;
        first.original = details(null, "175*250");
        SelectedFabric second = new SelectedFabric();
        second.fabricId = 5;
        second.original = details("正红", "175*250");
        Map<String, Object> other = new HashMap<>(current);
        other.put("fabric_id", 5);
        other.put("fabric_code", "FA002");
        other.put("fabric_color", "正红");
        when(repository.lockActiveMaterials(Arrays.asList(4, 5))).thenReturn(Arrays.asList(current, other));
        BatchEdit batch = new BatchEdit();
        batch.materials = Arrays.asList(first, second);
        return batch;
    }

    private Details details(String color, String width) {
        Details details = new Details();
        details.fabricName = "棉盖丝";
        details.fabricColor = color;
        details.fabricWidth = width;
        return details;
    }
}
