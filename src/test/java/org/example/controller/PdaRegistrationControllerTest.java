package org.example.controller;

import org.example.model.User;
import org.example.service.PdaRegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PdaRegistrationControllerTest {
    @Test
    void acceptsOnlyRegistrationFieldsAndReturnsNoPasswordOrToken() {
        PdaRegistrationService service = mock(PdaRegistrationService.class);
        PdaRegistrationController controller = new PdaRegistrationController();
        ReflectionTestUtils.setField(controller, "registrationService", service);
        User user = new User();
        user.setUserName("00123"); user.setNickName("张三"); user.setUserPwd("secret123");
        user.setId(1); user.setUserStatus(99); user.setCreateTime("forged");
        org.springframework.http.ResponseEntity<?> response = controller.register(user);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertFalse(response.getBody().toString().contains("secret123"));
        assertFalse(response.getBody().toString().contains("token"));
        verify(service).register("00123", "张三", "secret123");
        verifyNoMoreInteractions(service);
    }

    @Test
    void duplicateAndUnexpectedErrorsDoNotExposeDatabaseDetails() {
        PdaRegistrationService service = mock(PdaRegistrationService.class);
        PdaRegistrationController controller = new PdaRegistrationController();
        ReflectionTestUtils.setField(controller, "registrationService", service);
        User user = new User();
        user.setUserName("00123"); user.setNickName("张三"); user.setUserPwd("secret123");
        doThrow(new DuplicateKeyException("sensitive SQL")).when(service).register(anyString(), anyString(), anyString());
        assertEquals(HttpStatus.CONFLICT, controller.register(user).getStatusCode());
        doThrow(new RuntimeException("secret123")).when(service).register(anyString(), anyString(), anyString());
        org.springframework.http.ResponseEntity<?> response = controller.register(user);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertFalse(response.getBody().toString().contains("secret123"));
    }
}
