package com.footballiq.auth.service;

import com.footballiq.auth.dto.RegisterRequest;
import com.footballiq.common.exception.BusinessException;
import com.footballiq.user.service.UserAccountService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserAccountService userAccountService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_shouldReturn409WhenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("test@example.com");
        request.setPassword("Password123");

        when(userAccountService.existsByEmail("test@example.com")).thenReturn(true);

        BusinessException exception = assertThrows(BusinessException.class, () -> authService.register(request));

        assertEquals("Email already exists", exception.getMessage());
        assertEquals(HttpStatus.CONFLICT, exception.getStatus());

        verify(passwordEncoder, never()).encode(anyString());
        verify(userAccountService, never()).createUser(anyString(), anyString());
    }

    @Test
    void register_shouldReturn409WhenDatabaseRejectsDuplicateEmail() throws Exception {

        RegisterRequest request = new RegisterRequest();
        request.setEmail("test@example.com");
        request.setPassword("Password123");

        when(userAccountService.existsByEmail("test@example.com")).thenReturn(false);

        when(passwordEncoder.encode("Password123")).thenReturn("hashed-password");

        DataIntegrityViolationException exception = new DataIntegrityViolationException("Insert failed", new RuntimeException("Violation of UNIQUE KEY constraint 'UQ_users_email'"));

        when(userAccountService.createUser("test@example.com", "hashed-password")).thenThrow(exception);

        BusinessException businessException = assertThrows(BusinessException.class, () -> authService.register(request));

        assertEquals("Email already exists", businessException.getMessage());

        assertEquals(HttpStatus.CONFLICT, businessException.getStatus());

        verify(userAccountService).createUser("test@example.com", "hashed-password");
    }
}
