package org.example.service;

import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PdaRegistrationServiceTest {
    private AccessoriesRepository repository;
    private PdaRegistrationService service;

    @BeforeEach
    void setup() {
        repository = mock(AccessoriesRepository.class);
        service = new PdaRegistrationService();
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
    }

    @Test
    void createsAccountWithPreservedEmployeeNumberEncryptedPasswordAndNoRoles() {
        when(repository.Register(eq("00123"), anyString(), eq("张三"), anyString())).thenReturn(1);
        service.register(" 00123 ", " 张三 ", " secret123 ");
        ArgumentCaptor<String> password = ArgumentCaptor.forClass(String.class);
        verify(repository).Register(eq("00123"), password.capture(), eq("张三"), matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"));
        assertNotEquals(" secret123 ", password.getValue());
        assertTrue(new BCryptPasswordEncoder().matches(" secret123 ", password.getValue()));
        verify(repository).existsRegistrationAccountForUpdate("00123");
        verifyNoMoreInteractions(repository);
    }

    @Test
    void existingAccountIncludingDisabledCannotBeRegisteredOrOverwritten() {
        when(repository.existsRegistrationAccountForUpdate("00123")).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.register("00123", "张三", "secret123"));
        verify(repository, never()).Register(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void rejectsInvalidInputBeforeDatabaseAccess() {
        for (String account : new String[]{null, "", "   ", "001 23", "<script>"}) {
            assertThrows(IllegalArgumentException.class, () -> service.register(account, "张三", "secret123"));
        }
        assertThrows(IllegalArgumentException.class, () -> service.register("00123", " ", "secret123"));
        assertThrows(IllegalArgumentException.class, () -> service.register("00123", "张\n三", "secret123"));
        for (String password : new String[]{null, "12345", "      ", String.join("", java.util.Collections.nCopies(25, "密"))}) {
            assertThrows(IllegalArgumentException.class, () -> service.register("00123", "张三", password));
        }
        verifyNoInteractions(repository);
    }

    @Test
    void failedInsertCannotReportSuccess() {
        assertThrows(IllegalStateException.class, () -> service.register("00123", "张三", "secret123"));
    }
}
