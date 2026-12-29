package org.example.controller;

import org.example.DTO.AccessoryNameChangeRequest;
import org.example.service.AccessoryNameChangeService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AccessoryNameChangePermissionTest {
    @Configuration
    @EnableGlobalMethodSecurity(prePostEnabled = true)
    static class MethodSecurity {
    }

    @Test
    void onlyUserListPermissionsCanListReviewAndReadPendingCount() {
        AccessoryNameChangeService service = mock(AccessoryNameChangeService.class);
        when(service.pendingCount()).thenReturn(7L);
        AccessoryNameChangeRequest request = new AccessoryNameChangeRequest();
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(MethodSecurity.class);
            context.registerBean(AccessoryNameChangeController.class, () -> new AccessoryNameChangeController(service));
            context.refresh();
            AccessoryNameChangeController controller = context.getBean(AccessoryNameChangeController.class);

            authenticate();
            assertThrows(AccessDeniedException.class, () -> controller.list(request));
            assertThrows(AccessDeniedException.class, () -> controller.review(request, () -> "tester"));
            assertThrows(AccessDeniedException.class, controller::pendingCount);
            verifyNoInteractions(service);
            controller.submit(request, () -> "tester");
            verify(service).submit(request, "tester");

            authenticate("fl:user:list");
            controller.list(request);
            assertEquals(Collections.singletonMap("count", 7L), controller.pendingCount().get("data"));
            authenticate("system:user:list");
            controller.review(request, () -> "tester");
            assertEquals(Collections.singletonMap("count", 7L), controller.pendingCount().get("data"));
            verify(service).list(request);
            verify(service).review(request, "tester");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void authenticate(String... permissions) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "tester", null, AuthorityUtils.createAuthorityList(permissions)));
    }
}
