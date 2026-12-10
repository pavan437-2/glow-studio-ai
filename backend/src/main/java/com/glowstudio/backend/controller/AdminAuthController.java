package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.AdminLoginRequest;
import com.glowstudio.backend.dto.AdminAuthResponse;
import com.glowstudio.backend.dto.CsrfTokenResponse;

import com.glowstudio.backend.model.AdminUser;
import com.glowstudio.backend.repository.AdminUserRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;

import org.springframework.security.web.context.SecurityContextRepository;

import org.springframework.security.web.csrf.CsrfToken;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
public class AdminAuthController {

    private final AuthenticationManager authenticationManager;

    private final SecurityContextRepository securityContextRepository;

    private final SessionAuthenticationStrategy
            sessionAuthenticationStrategy;

    private final AdminUserRepository adminUserRepository;

    public AdminAuthController(

            AuthenticationManager authenticationManager,

            SecurityContextRepository securityContextRepository,

            SessionAuthenticationStrategy
                    sessionAuthenticationStrategy,

            AdminUserRepository adminUserRepository

    ) {

        this.authenticationManager =
                authenticationManager;

        this.securityContextRepository =
                securityContextRepository;

        this.sessionAuthenticationStrategy =
                sessionAuthenticationStrategy;

        this.adminUserRepository =
                adminUserRepository;
    }

    // 1. Retrieve CSRF token.

    @GetMapping("/csrf")
    public ResponseEntity<CsrfTokenResponse> getCsrfToken(

            CsrfToken csrfToken

    ) {

        CsrfTokenResponse response =
                new CsrfTokenResponse(

                        csrfToken.getHeaderName(),

                        csrfToken.getParameterName(),

                        csrfToken.getToken()
                );

        return ResponseEntity.ok()

                .cacheControl(CacheControl.noStore())

                .body(response);
    }

    // 2. Authenticate administrator.

    @PostMapping("/login")
    public ResponseEntity<AdminAuthResponse> login(

            @Valid @RequestBody AdminLoginRequest loginRequest,

            HttpServletRequest request,

            HttpServletResponse response

    ) {

        String email = loginRequest.email()

                .trim()

                .toLowerCase(Locale.ROOT);

        String password = loginRequest.password();

        // BCrypt accepts a maximum of 72 bytes.

        if (password.getBytes(
                StandardCharsets.UTF_8
        ).length > 72) {

            throw new ResponseStatusException(

                    HttpStatus.UNAUTHORIZED,

                    "Invalid email or password"
            );
        }

        Authentication authentication;

        try {

            authentication =
                    authenticationManager.authenticate(

                            UsernamePasswordAuthenticationToken
                                    .unauthenticated(
                                            email,
                                            password
                                    )
                    );

        } catch (AuthenticationException exception) {

            throw new ResponseStatusException(

                    HttpStatus.UNAUTHORIZED,

                    "Invalid email or password"
            );
        }

        AdminUser admin = adminUserRepository

                .findByEmailIgnoreCase(
                        authentication.getName()
                )

                .filter(AdminUser::isActive)

                .orElseThrow(() ->

                        new ResponseStatusException(

                                HttpStatus.UNAUTHORIZED,

                                "Administrator account unavailable"
                        )
                );

        // Update successful login timestamp.

        admin.setLastLoginAt(Instant.now());

        admin.setUpdatedAt(Instant.now());

        adminUserRepository.save(admin);

        // Ensure session exists.

        request.getSession(true);

        // Rotate session identifier and CSRF token.

        sessionAuthenticationStrategy.onAuthentication(

                authentication,

                request,

                response
        );

        // Create authenticated security context.

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);

        // Persist authentication in HTTP session.

        securityContextRepository.saveContext(

                context,

                request,

                response
        );

        return ResponseEntity.ok()

                .cacheControl(CacheControl.noStore())

                .body(mapAdminResponse(admin));
    }

    // 3. Retrieve current administrator.

    @GetMapping("/me")
    public ResponseEntity<AdminAuthResponse> getCurrentAdmin(

            Authentication authentication,

            HttpServletRequest request

    ) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(

                    HttpStatus.UNAUTHORIZED,

                    "Authentication required"
            );
        }

        AdminUser admin = adminUserRepository

                .findByEmailIgnoreCase(
                        authentication.getName()
                )

                .filter(AdminUser::isActive)

                .orElse(null);

        if (admin == null) {

            var session = request.getSession(false);

            if (session != null) {

                session.invalidate();
            }

            SecurityContextHolder.clearContext();

            throw new ResponseStatusException(

                    HttpStatus.UNAUTHORIZED,

                    "Administrator account unavailable"
            );
        }

        return ResponseEntity.ok()

                .cacheControl(CacheControl.noStore())

                .body(mapAdminResponse(admin));
    }

    // Convert database model into safe response.

    private AdminAuthResponse mapAdminResponse(

            AdminUser admin

    ) {

        return new AdminAuthResponse(

                admin.getId(),

                admin.getName(),

                admin.getEmail(),

                admin.getRole(),

                true
        );
    }
}