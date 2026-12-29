package org.example.timing.control;

import org.example.timing.service.TimingAttendanceService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TimingAttendancePermissionTest {
    @Configuration
    @EnableGlobalMethodSecurity(prePostEnabled = true)
    static class Config {
        @Bean TimingAttendanceService service() { return mock(TimingAttendanceService.class); }
        @Bean TimingAttendanceController controller(TimingAttendanceService service) { return new TimingAttendanceController(service); }
    }

    @Test
    void requiresSummaryPermissionBeforeAnyAttendanceRead() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Config.class)) {
            TimingAttendanceController controller = context.getBean(TimingAttendanceController.class);
            TimingAttendanceService service = context.getBean(TimingAttendanceService.class);
            SecurityContextHolder.clearContext();
            assertThrows(AuthenticationCredentialsNotFoundException.class,
                    () -> controller.check(Collections.singletonMap("date", "2026-11-14")));
            login("system:page:timingPeople");
            assertThrows(AccessDeniedException.class,
                    () -> controller.check(Collections.singletonMap("date", "2026-11-14")));
            verifyNoInteractions(service);
            login("system:page:timingSummary");
            assertEquals(200, controller.check(Collections.singletonMap("date", "2026-11-14")).getStatusCodeValue());
            login("*");
            assertEquals(200, controller.check(Collections.singletonMap("date", "2026-11-14")).getStatusCodeValue());
            verify(service, times(2)).check("2026-11-14");
        } finally { SecurityContextHolder.clearContext(); }
    }

    private void login(String permission) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "tester", null, Collections.singletonList(new SimpleGrantedAuthority(permission))));
    }
}
