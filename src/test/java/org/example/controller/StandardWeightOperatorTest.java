package org.example.controller;

import org.example.model.Accessories;
import org.example.service.AccessoriesService;
import org.example.service.PermissionService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StandardWeightOperatorTest {
    @Test
    void pcEditUsesAuthenticatedUpdater() {
        AccessoriesController controller = new AccessoriesController();
        AccessoriesService service = mock(AccessoriesService.class);
        PermissionService permissions = mock(PermissionService.class);
        ReflectionTestUtils.setField(controller, "accessoriesService", service);
        ReflectionTestUtils.setField(controller, "permissionService", permissions);
        Accessories request = new Accessories();
        request.setStandardUser("伪造姓名");
        when(permissions.findDisplayNameByUsername("worker01")).thenReturn("张三");
        when(service.updateFlBase(request)).thenReturn(true);
        assertEquals(HttpStatus.OK, controller.updateFlBase(request,
                new UsernamePasswordAuthenticationToken("worker01", null, Collections.emptyList())).getStatusCode());
        assertEquals("张三", request.getStandardUser());
        verify(service).updateFlBase(request);
    }

    @Test
    void recordsAuthenticatedDisplayNameInsteadOfClientSuppliedName() {
        AccessoriesController controller = new AccessoriesController();
        AccessoriesService service = mock(AccessoriesService.class);
        PermissionService permissions = mock(PermissionService.class);
        ReflectionTestUtils.setField(controller, "accessoriesService", service);
        ReflectionTestUtils.setField(controller, "permissionService", permissions);
        Accessories request = new Accessories();
        request.setStandardUser("客户端传入的其他姓名");
        when(permissions.findDisplayNameByUsername("worker01")).thenReturn("张三");
        when(service.updateAccessoryStandardWeight(request)).thenReturn(request);
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken("worker01", null, Collections.emptyList());

        assertEquals(HttpStatus.OK, controller.updateAccessoryStandardWeight(request, authentication).getStatusCode());
        assertEquals("张三", request.getStandardUser());
        verify(service).updateAccessoryStandardWeight(request);
    }

    @Test
    void rejectsUnauthenticatedSubmissionsBeforeWriting() {
        AccessoriesController controller = new AccessoriesController();
        AccessoriesService service = mock(AccessoriesService.class);
        ReflectionTestUtils.setField(controller, "accessoriesService", service);
        assertEquals(HttpStatus.UNAUTHORIZED,
                controller.updateAccessoryStandardWeight(new Accessories(), null).getStatusCode());
        verifyNoInteractions(service);
    }
}
