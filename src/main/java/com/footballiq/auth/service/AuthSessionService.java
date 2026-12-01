package com.footballiq.auth.service;

import com.footballiq.auth.dto.LoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.web.csrf.CsrfToken;

import java.util.Locale;

@Service
public class AuthSessionService {

    private static final String LOGIN_ERROR_MESSAGE = "Thông tin đăng nhập không chính xác hoặc tài khoản không thể đăng nhập.";

    private final AuthenticationManager authenticationManager;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
    private final SecurityContextRepository securityContextRepository;
    private final CsrfTokenRepository csrfTokenRepository;

    public AuthSessionService(AuthenticationManager authenticationManager, SessionAuthenticationStrategy sessionAuthenticationStrategy, SecurityContextRepository securityContextRepository, CsrfTokenRepository csrfTokenRepository) {
        this.authenticationManager = authenticationManager;
        this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
        this.securityContextRepository = securityContextRepository;
        this.csrfTokenRepository = csrfTokenRepository;
    }

    public Authentication login(LoginRequest loginRequest, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String email = loginRequest.getEmail().trim().toLowerCase(Locale.ROOT);

        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, loginRequest.getPassword()));
        } catch (BadCredentialsException | DisabledException exception) {
            throw new BadCredentialsException(LOGIN_ERROR_MESSAGE, exception);
        }

        sessionAuthenticationStrategy.onAuthentication(authentication, httpRequest, httpResponse);

        SecurityContext context = SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);

        try {
            securityContextRepository.saveContext(context, httpRequest, httpResponse);
            CsrfToken csrfToken = csrfTokenRepository.generateToken(httpRequest);
            csrfTokenRepository.saveToken(csrfToken, httpRequest, httpResponse);
            httpResponse.setHeader("X-CSRF-TOKEN", csrfToken.getToken());
        } catch (RuntimeException exception) {
            SecurityContextHolder.clearContext();
            throw exception;
        }

        return authentication;
    }
}