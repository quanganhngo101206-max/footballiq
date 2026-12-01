package com.footballiq.auth.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    // REGISTER TESTS

    @Test
    void register_shouldRejectPasswordShorterThan8Characters() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("test@example.com");
        request.setPassword("1234567");

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void register_shouldAcceptPasswordWithExactly72Utf8Bytes() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("test@example.com");
        request.setPassword("ấ".repeat(24));

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void register_shouldRejectPasswordExceeding72Utf8Bytes() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("test@example.com");
        request.setPassword("ấ".repeat(25));

        assertFalse(validator.validate(request).isEmpty());
    }

    // LOGIN TESTS

    @Test
    void login_shouldAcceptPasswordWithExactly72Utf8Bytes() {
        LoginRequest request = new LoginRequest();
        request.setEmail("test@example.com");
        request.setPassword("ấ".repeat(24));

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void login_shouldRejectPasswordExceeding72Utf8Bytes() {
        LoginRequest request = new LoginRequest();
        request.setEmail("test@example.com");
        request.setPassword("ấ".repeat(25));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void login_shouldRejectBlankPassword() {
        LoginRequest request = new LoginRequest();
        request.setEmail("test@example.com");
        request.setPassword(" ");

        assertFalse(validator.validate(request).isEmpty());
    }
}
