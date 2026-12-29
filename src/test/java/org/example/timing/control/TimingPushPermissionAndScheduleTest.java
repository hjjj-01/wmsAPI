package org.example.timing.control;

import org.example.task.TimingAttendancePushTask;
import org.example.timing.service.TimingAttendancePushService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TimingPushPermissionAndScheduleTest {
    @Configuration @EnableGlobalMethodSecurity(prePostEnabled = true)
    static class Config {
        @Bean TimingAttendancePushService service() { return mock(TimingAttendancePushService.class); }
        @Bean TimingAttendancePushController controller(TimingAttendancePushService service) { return new TimingAttendancePushController(service); }
    }

    @Test void pushControllerIsDisabled() {
        assertNull(TimingAttendancePushController.class.getAnnotation(org.springframework.web.bind.annotation.RestController.class));
        assertNull(TimingAttendancePushController.class.getAnnotation(org.springframework.web.bind.annotation.RequestMapping.class));
    }

    @Test void scheduledAnnotationsAreDisabledAndMethodsDoNotSend() throws Exception {
        for (String method : Arrays.asList("sendDaily", "sendOverdue")) {
            Scheduled schedule = TimingAttendancePushTask.class.getMethod(method).getAnnotation(Scheduled.class);
            assertNull(schedule);
        }
        TimingAttendancePushService service = mock(TimingAttendancePushService.class);
        new TimingAttendancePushTask(service, true, true).sendDaily();
        new TimingAttendancePushTask(service, true, true).sendOverdue();
        verifyNoInteractions(service);
    }
}
