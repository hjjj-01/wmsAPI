package org.example.controller;

import org.example.DTO.AccessoryBatchStandardWeightRequest;
import org.example.service.AccessoriesService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccessoryBatchWeightControllerTest {
    @Test
    void requiresLoginButPreservesExplicitlyEnteredStocktaker() {
        AccessoriesController controller = new AccessoriesController();
        AccessoriesService service = mock(AccessoriesService.class);
        ReflectionTestUtils.setField(controller, "accessoriesService", service);
        AccessoryBatchStandardWeightRequest request = new AccessoryBatchStandardWeightRequest();
        request.setStandardUser("李四");
        assertEquals(HttpStatus.UNAUTHORIZED, controller.batchUpdateStandardWeight(request, null).getStatusCode());
        verifyNoInteractions(service);
        when(service.batchUpdateStandardWeight(request)).thenReturn(2);
        assertEquals(HttpStatus.OK, controller.batchUpdateStandardWeight(request,
                new UsernamePasswordAuthenticationToken("worker01", null, Collections.emptyList())).getStatusCode());
        assertEquals("李四", request.getStandardUser());
        verify(service).batchUpdateStandardWeight(request);
    }
}
