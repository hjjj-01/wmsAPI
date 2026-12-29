package org.example.timing.control;

import org.example.timing.service.TimingService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TimingSubmitterPermissionTest {
    @Configuration
    @EnableGlobalMethodSecurity(prePostEnabled = true)
    static class Config {
        @Bean TimingService service() { return mock(TimingService.class); }
        @Bean TimingController controller(TimingService service) { return new TimingController(service); }
    }

    @Test
    void onlyPeopleManagersCanHideRestoreOrReadHiddenRoster() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Config.class)) {
            TimingController controller = context.getBean(TimingController.class);
            TimingService service = context.getBean(TimingService.class);
            Map<String, String> input = Collections.singletonMap("name", "张三");
            SecurityContextHolder.clearContext();
            assertThrows(AuthenticationCredentialsNotFoundException.class, () -> controller.hideSubmitter(input));
            assertThrows(AuthenticationCredentialsNotFoundException.class, () -> controller.restoreSubmitter(input));
            assertThrows(AuthenticationCredentialsNotFoundException.class, controller::listManagedSubmitters);
            login("system:page:timingSummary");
            assertThrows(AccessDeniedException.class, () -> controller.hideSubmitter(input));
            assertThrows(AccessDeniedException.class, () -> controller.restoreSubmitter(input));
            assertThrows(AccessDeniedException.class, controller::listManagedSubmitters);
            verifyNoInteractions(service);
            login("system:page:timingPeople");
            assertEquals(200, controller.hideSubmitter(input).get("code"));
            assertEquals(200, controller.restoreSubmitter(input).get("code"));
            assertEquals(200, controller.listManagedSubmitters().get("code"));
            verify(service).setSubmitterHidden("张三", true);
            verify(service).setSubmitterHidden("张三", false);
            verify(service).managedSubmitters();
            login("*");
            assertEquals(200, controller.hideSubmitter(input).get("code"));
        } finally { SecurityContextHolder.clearContext(); }
    }

    private void login(String permission) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "tester", null, Collections.singletonList(new SimpleGrantedAuthority(permission))));
    }
}
