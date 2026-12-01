package com.footballiq.auth.service;

import com.footballiq.auth.dto.AuthResponse;
import com.footballiq.auth.dto.RegisterRequest;
import com.footballiq.common.exception.BusinessException;
import com.footballiq.user.entity.User;
import com.footballiq.user.service.UserAccountService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserAccountService userAccountService;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserAccountService userAccountService, PasswordEncoder passwordEncoder) {
        this.userAccountService = userAccountService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.getEmail());

        if (userAccountService.existsByEmail(email)) {
            throw new BusinessException("Email already exists", HttpStatus.CONFLICT);
        }

        String passwordHash = passwordEncoder.encode(request.getPassword());

        User savedUser;

        try{
            savedUser = userAccountService.createUser(email, passwordHash);
        }catch (DataIntegrityViolationException e){
            if(isDuplicateEmail(e)){
                throw new BusinessException("Email already exists", HttpStatus.CONFLICT);
            }
            throw e;
        }

        return new AuthResponse(savedUser.getEmail(), savedUser.getRole());
    }

    private boolean isDuplicateEmail(DataIntegrityViolationException e) {
        Throwable current = e;
        while (current != null) {
            String message = current.getMessage();
            if(message != null && message.contains("UQ_users_email")){
                return true;
            }
            current = current.getCause() == current ? null : current.getCause();
        }
        return false;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}