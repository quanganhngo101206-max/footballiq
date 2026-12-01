package com.footballiq.auth.controller;

import com.footballiq.auth.dto.AuthResponse;
import com.footballiq.auth.dto.LoginRequest;
import com.footballiq.auth.dto.RegisterRequest;
import com.footballiq.auth.dto.UserProfileUpdateRequest;
import com.footballiq.auth.service.AuthService;
import com.footballiq.user.entity.User;
import com.footballiq.auth.service.AuthSessionService;
import com.footballiq.common.response.ApiResponse;
import com.footballiq.user.service.UserAccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthSessionService authSessionService;
    private final UserAccountService userAccountService;

    public AuthController(AuthService authService, AuthSessionService authSessionService, UserAccountService userAccountService) {
        this.authService = authService;
        this.authSessionService = authSessionService;
        this.userAccountService = userAccountService;
    }

    // UC01 - Đăng ký
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse authResponse = authService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Đăng ký thành công", authResponse));
    }

    // UC02 - Đăng nhập
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        Authentication authentication = authSessionService.login(request, httpRequest, httpResponse);

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        AuthResponse authResponse = toAuthResponse(userDetails);

        return ResponseEntity.ok(ApiResponse.success("Đăng nhập thành công", authResponse));
    }

    // UC03 - Logout do Spring Security xử lý

    // Lấy thông tin tài khoản hiện tại
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<AuthResponse>> me(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userAccountService.getProfile(userDetails.getUsername());
        AuthResponse authResponse = toAuthResponse(user);

        return ResponseEntity.ok(ApiResponse.success("Lấy thông tin tài khoản thành công", authResponse));
    }

    // Cập nhật thông tin cá nhân
    @PutMapping("/me")
    public ResponseEntity<ApiResponse<AuthResponse>> updateProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody UserProfileUpdateRequest request) {

        User user = userAccountService.updateProfile(userDetails.getUsername(), request);
        AuthResponse authResponse = toAuthResponse(user);

        return ResponseEntity.ok(ApiResponse.success("Cập nhật thông tin tài khoản thành công", authResponse));
    }

    // Chuyển UserDetails thành AuthResponse (dùng cho login)
    private AuthResponse toAuthResponse(UserDetails userDetails) {
        String role = userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority).filter(authority -> authority.startsWith("ROLE_")).map(authority -> authority.substring(5)).findFirst().orElse("USER");

        return new AuthResponse(userDetails.getUsername(), role);
    }

    // Chuyển User entity thành AuthResponse (dùng cho me và updateProfile)
    private AuthResponse toAuthResponse(User user) {
        String role = user.getRole();
        String countryCode = user.getPreferredCountry() != null ? user.getPreferredCountry().getCode() : null;
        String countryName = user.getPreferredCountry() != null ? user.getPreferredCountry().getName() : null;

        return new AuthResponse(
                user.getEmail(),
                role,
                countryCode,
                countryName,
                user.getPreferredLanguage(),
                user.getTimezone()
        );
    }
}
