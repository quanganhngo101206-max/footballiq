package com.footballiq.security.config;

import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.Http403ForbiddenEntryPoint;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import tools.jackson.databind.json.JsonMapper;
import com.footballiq.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.DelegatingSecurityContextRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.io.IOException;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JsonMapper jsonMapper;

    public SecurityConfig(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new DelegatingSecurityContextRepository(new RequestAttributeSecurityContextRepository(), new HttpSessionSecurityContextRepository());
    }

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        return new HttpSessionCsrfTokenRepository();
    }

    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy(CsrfTokenRepository csrfTokenRepository) {
        return new CompositeSessionAuthenticationStrategy(List.of(new ChangeSessionIdAuthenticationStrategy(), new CsrfAuthenticationStrategy(csrfTokenRepository)));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository securityContextRepository, CsrfTokenRepository csrfTokenRepository) throws Exception {
        RequestMatcher apiRequestMatcher = request -> {
            String contextPath = request.getContextPath();
            String requestPath = request.getRequestURI().substring(contextPath.length());

            return requestPath.startsWith("/api/v1/");
        };

        AuthenticationEntryPoint apiAuthenticationEntryPoint = (request, response, exception) -> writeErrorResponse(response, HttpStatus.UNAUTHORIZED, "Authentication required");

        AccessDeniedHandler apiAccessDeniedHandler = (request, response, exception) -> writeErrorResponse(response, HttpStatus.FORBIDDEN, "Access denied");
        http
                .csrf(csrf -> {
                    CsrfTokenRequestAttributeHandler requestHandler =
                            new CsrfTokenRequestAttributeHandler();

                    csrf.csrfTokenRepository(csrfTokenRepository)
                            .csrfTokenRequestHandler(requestHandler)
                            .ignoringRequestMatchers(
                                    "/api/v1/auth/register",
                                    "/api/v1/auth/login"
                            );
                }).formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .requestCache(cache -> cache.disable())
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation().changeSessionId())
                .authorizeHttpRequests(auth -> auth.requestMatchers(HttpMethod.GET, "/api/v1/home").permitAll()
                        // Static resources
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                        // Auth pages (Thymeleaf)
                        .requestMatchers("/login", "/register").permitAll()
                        // Public pages (Thymeleaf)
                        .requestMatchers(
                                "/",
                                "/home",
                                "/matches",
                                "/matches/**",
                                "/teams"
                        ).permitAll()
                        // Followed teams page requires login
                        .requestMatchers("/teams/followed").authenticated()
                        // Team profile is public
                        .requestMatchers("/teams/*").permitAll()
                        // Follow/unfollow actions require login
                        .requestMatchers("/teams/*/follow", "/teams/*/unfollow").authenticated()
                        // Auth API — anonymous only (đã login không cần vào đây)
                        .requestMatchers("/api/v1/auth/register", "/api/v1/auth/login").anonymous()
                        // Logout
                        .requestMatchers("/api/v1/auth/logout").authenticated()
                        // Admin pages and API
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        // GET match data — public
                        .requestMatchers(HttpMethod.GET, "/api/v1/matches/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/competitions/**").permitAll()
                        // GET team data — public
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/teams",
                                "/api/v1/teams/**"
                        ).permitAll()
                        // Mọi /api/v1 còn lại — cần login
                        .requestMatchers("/api/v1/**").authenticated()
                        // Thymeleaf pages còn lại
                        .anyRequest()
                        .denyAll())
                .logout(logout -> logout.logoutUrl("/api/v1/auth/logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) -> {
                            String accept = request.getHeader("Accept");

                            if (accept != null && accept.contains(MediaType.TEXT_HTML_VALUE)) {
                                response.sendRedirect("/login?logout");
                            } else {
                                response.setStatus(HttpStatus.OK.value());
                            }
                        }))
                .exceptionHandling(ex -> ex.defaultAuthenticationEntryPointFor(apiAuthenticationEntryPoint, apiRequestMatcher)
                        .defaultAuthenticationEntryPointFor(new Http403ForbiddenEntryPoint(), request -> !apiRequestMatcher.matches(request))
                        .defaultAccessDeniedHandlerFor(apiAccessDeniedHandler, apiRequestMatcher)
                        .defaultAccessDeniedHandlerFor(new AccessDeniedHandlerImpl(), request -> !apiRequestMatcher.matches(request)));

        return http.build();
    }

    private void writeErrorResponse(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        jsonMapper.writeValue(response.getOutputStream(), ApiResponse.error(message));
    }
}