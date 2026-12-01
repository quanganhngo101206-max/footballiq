package com.footballiq.auth.service;

import com.footballiq.auth.dto.RegisterRequest;
import com.footballiq.user.entity.User;
import com.footballiq.user.service.UserAccountService;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
@ConditionalOnProperty(
        prefix = "footballiq.admin.bootstrap",
        name = "enabled",
        havingValue = "true"
)
public class AdminAccountBootstrapRunner implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(AdminAccountBootstrapRunner.class);

    private final String email;
    private final String password;
    private final UserAccountService userAccountService;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;

    public AdminAccountBootstrapRunner(
            @Value("${footballiq.admin.bootstrap.email:}") String email,
            @Value("${footballiq.admin.bootstrap.password:}") String password,
            UserAccountService userAccountService,
            PasswordEncoder passwordEncoder,
            Validator validator
    ) {
        this.email = email;
        this.password = password;
        this.userAccountService = userAccountService;
        this.passwordEncoder = passwordEncoder;
        this.validator = validator;
    }

    @Override
    public void run(ApplicationArguments args) {
        String normalizedEmail = email == null
                ? ""
                : email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Admin bootstrap requires a valid email and a password that meets registration rules."
            );
        }

        RegisterRequest credentials = new RegisterRequest();
        credentials.setEmail(normalizedEmail);
        credentials.setPassword(password);
        if (!validator.validate(credentials).isEmpty()) {
            throw new IllegalStateException(
                    "Admin bootstrap requires a valid email and a password that meets registration rules."
            );
        }

        User existing = userAccountService.findByEmail(normalizedEmail).orElse(null);
        if (existing != null) {
            if (!"ADMIN".equals(existing.getRole())) {
                userAccountService.promoteToAdmin(normalizedEmail);
                log.info("Configured existing account was promoted to Admin.");
                return;
            }

            log.info("Admin bootstrap skipped because the configured admin account already exists.");
            return;
        }

        userAccountService.createAdminUser(
                normalizedEmail,
                passwordEncoder.encode(password)
        );
        log.info("Admin account bootstrap completed.");
    }
}