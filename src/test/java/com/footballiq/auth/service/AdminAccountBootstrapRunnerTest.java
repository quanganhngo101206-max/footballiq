package com.footballiq.auth.service;

import com.footballiq.user.entity.User;
import com.footballiq.user.service.UserAccountService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;

class AdminAccountBootstrapRunnerTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void run_shouldCreateAdminWithNormalizedEmailAndEncodedPassword() {
        UserAccountService userAccountService = mock(UserAccountService.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(userAccountService.findByEmail("admin@example.com"))
                .thenReturn(Optional.empty());
        when(passwordEncoder.encode("AdminPassword123"))
                .thenReturn("bcrypt-hash");

        AdminAccountBootstrapRunner runner = runner(
                " Admin@Example.com ",
                "AdminPassword123",
                userAccountService,
                passwordEncoder
        );

        runner.run(null);

        verify(userAccountService)
                .createAdminUser("admin@example.com", "bcrypt-hash");
    }

    @Test
    void run_shouldPromoteConfiguredExistingUserWithoutChangingPassword() {
        UserAccountService userAccountService = mock(UserAccountService.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        User existingUser = new User();
        existingUser.setRole("USER");
        when(userAccountService.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(existingUser));

        AdminAccountBootstrapRunner runner = runner(
                "admin@example.com",
                "AdminPassword123",
                userAccountService,
                passwordEncoder
        );

        runner.run(null);

        verify(passwordEncoder, never()).encode("AdminPassword123");
        verify(userAccountService).promoteToAdmin("admin@example.com");
        verify(userAccountService, never())
                .createAdminUser(anyString(), anyString());
    }

    @Test
    void run_shouldSkipExistingAdminWithoutChangingCredentials() {
        UserAccountService userAccountService = mock(UserAccountService.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        User existingAdmin = new User();
        existingAdmin.setRole("ADMIN");
        when(userAccountService.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(existingAdmin));

        AdminAccountBootstrapRunner runner = runner(
                "admin@example.com",
                "AdminPassword123",
                userAccountService,
                passwordEncoder
        );

        runner.run(null);

        verify(passwordEncoder, never()).encode("AdminPassword123");
        verify(userAccountService, never()).promoteToAdmin(anyString());
        verify(userAccountService, never())
                .createAdminUser(anyString(), anyString());
    }

    @Test
    void run_shouldRejectInvalidBootstrapCredentials() {
        UserAccountService userAccountService = mock(UserAccountService.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        AdminAccountBootstrapRunner runner = runner(
                "not-an-email",
                "short",
                userAccountService,
                passwordEncoder
        );

        assertThrows(IllegalStateException.class, () -> runner.run(null));

        verify(userAccountService, never()).findByEmail(anyString());
        verify(passwordEncoder, never()).encode(anyString());
    }

    private static AdminAccountBootstrapRunner runner(
            String email,
            String password,
            UserAccountService userAccountService,
            PasswordEncoder passwordEncoder
    ) {
        return new AdminAccountBootstrapRunner(
                email,
                password,
                userAccountService,
                passwordEncoder,
                validator
        );
    }
}
