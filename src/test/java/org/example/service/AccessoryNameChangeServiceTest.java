package org.example.service;

import org.example.DTO.AccessoryNameChangeRequest;
import org.example.DTO.AccessoryNameChangeRequest.Names;
import org.example.repository.AccessoryNameChangeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.dao.DuplicateKeyException;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AccessoryNameChangeServiceTest {
    private final AccessoryNameChangeRepository repository = mock(AccessoryNameChangeRepository.class);
    private final PermissionService permissions = mock(PermissionService.class);
    private final AccessoryNameChangeService service = new AccessoryNameChangeService(repository, permissions);
    private final Map<String, Object> material = new LinkedHashMap<>();
    private final Map<String, Object> change = new LinkedHashMap<>();

    @BeforeEach
    void setup() {
        material.put("fl_id", 3);
        material.put("fl_code", "FL001");
        material.put("fl_name", "圆腰绳");
        material.put("fl_color", null);
        material.put("fl_type", "0.6*145cm");
        material.put("fl_all_name", "圆腰绳0.6*145cm");
        change.put("fl_id", 3);
        change.put("fl_code", "FL001");
        change.put("status", "PENDING");
        change.put("old_name", "圆腰绳");
        change.put("old_color", null);
        change.put("old_spec", "0.6*145cm");
        change.put("old_full_name", "圆腰绳0.6*145cm");
        when(repository.activeMaterial("FL001", false)).thenReturn(material);
        when(repository.activeMaterial("FL001", true)).thenReturn(material);
        when(repository.lockRequest(15L)).thenReturn(change);
        when(permissions.findDisplayNameByUsername("applicant")).thenReturn("申请人");
        when(permissions.findDisplayNameByUsername("reviewer")).thenReturn("审批人");
    }

    @Test
    void pendingCountIncludesOnlyPendingRequestsWithoutCodeFilter() {
        when(repository.count("", "PENDING")).thenReturn(7L);
        assertEquals(7L, service.pendingCount());
        verify(repository).count("", "PENDING");
    }

    @Test
    void submitPreservesSpecAndOnlyCreatesApprovalRequest() {
        AccessoryNameChangeRequest request = proposal();
        service.submit(request, "applicant");
        verify(repository).create(eq(material), argThat(names -> "圆腰绳".equals(names.flName) &&
                "黑色".equals(names.flColor) && "0.6*145cm".equals(names.flType)),
                eq("圆腰绳黑色0.6*145cm"), eq("applicant"), eq("申请人"));
        verify(repository, never()).updateMaterial(anyMap());
    }

    @Test
    void duplicatePendingApplicationIsRejected() {
        doThrow(new DuplicateKeyException("pending")).when(repository)
                .create(anyMap(), any(Names.class), anyString(), anyString(), anyString());
        assertThrows(IllegalArgumentException.class, () -> service.submit(proposal(), "applicant"));
        verify(repository, never()).updateMaterial(anyMap());
    }

    @Test
    void approvalUpdatesLockedMaterialAndMarksRequestOnce() {
        AccessoryNameChangeRequest request = decision("APPROVED");
        service.review(request, "reviewer");
        change.put("status", "APPROVED");
        service.review(request, "reviewer");

        InOrder order = inOrder(repository);
        order.verify(repository).lockRequest(15L);
        order.verify(repository).activeMaterial("FL001", true);
        order.verify(repository).updateMaterial(change);
        order.verify(repository).review(15L, "APPROVED", "reviewer", "审批人");
        order.verify(repository).lockRequest(15L);
        order.verifyNoMoreInteractions();
    }

    @Test
    void staleApprovalIsBlockedButCanBeRejected() {
        material.put("fl_type", "已在档案修改规格");
        assertThrows(IllegalArgumentException.class, () -> service.review(decision("APPROVED"), "reviewer"));
        verify(repository, never()).review(anyLong(), anyString(), anyString(), anyString());

        service.review(decision("REJECTED"), "reviewer");
        verify(repository).review(15L, "REJECTED", "reviewer", "审批人");
        verify(repository, never()).updateMaterial(anyMap());
    }

    private AccessoryNameChangeRequest proposal() {
        AccessoryNameChangeRequest request = new AccessoryNameChangeRequest();
        request.flCode = "FL001";
        request.original = new Names();
        request.original.flName = "圆腰绳";
        request.original.flType = "0.6*145cm";
        request.proposed = new Names();
        request.proposed.flName = "圆腰绳";
        request.proposed.flColor = " 黑色 ";
        request.proposed.flType = "0.6*145cm";
        return request;
    }

    private AccessoryNameChangeRequest decision(String status) {
        AccessoryNameChangeRequest request = new AccessoryNameChangeRequest();
        request.id = 15L;
        request.status = status;
        return request;
    }
}
