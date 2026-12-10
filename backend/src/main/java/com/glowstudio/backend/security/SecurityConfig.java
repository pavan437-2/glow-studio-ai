package com.glowstudio.backend.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;

import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import jakarta.servlet.DispatcherType;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Authentication provider.

    @Bean
    public AuthenticationManager authenticationManager(

            AdminUserDetailsService userDetailsService,

            PasswordEncoder passwordEncoder

    ) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(
                        userDetailsService
                );

        provider.setPasswordEncoder(
                passwordEncoder
        );

        return new ProviderManager(provider);
    }

    // Store authentication in HTTP session.

    @Bean
    public SecurityContextRepository
    securityContextRepository() {

        return new HttpSessionSecurityContextRepository();
    }

    // Store CSRF token in HTTP session.

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {

        return new HttpSessionCsrfTokenRepository();
    }

    // Session fixation protection and CSRF rotation.

    @Bean
    public SessionAuthenticationStrategy
    sessionAuthenticationStrategy(

            CsrfTokenRepository csrfTokenRepository

    ) {

        return new CompositeSessionAuthenticationStrategy(

                List.of(

                        new ChangeSessionIdAuthenticationStrategy(),

                        new CsrfAuthenticationStrategy(
                                csrfTokenRepository
                        )
                )
        );
    }

    // Main security configuration.

    @Bean
    public SecurityFilterChain securityFilterChain(

            HttpSecurity http,

            SecurityContextRepository securityContextRepository,

            CsrfTokenRepository csrfTokenRepository

    ) throws Exception {

        http

                // Enable CORS integration.

                .cors(cors -> {})

                // Enable CSRF protection.

                .csrf(csrf -> csrf

                        .csrfTokenRepository(
                                csrfTokenRepository
                        )
                )

                // Store authentication in session.

                .securityContext(context -> context

                        .securityContextRepository(
                                securityContextRepository
                        )

                        .requireExplicitSave(true)
                )

                .sessionManagement(session -> session

                        .sessionCreationPolicy(
                                SessionCreationPolicy.IF_REQUIRED
                        )
                )

                // Disable default Spring login page.

                .formLogin(form -> form.disable())

                // Disable HTTP Basic authentication.

                .httpBasic(basic -> basic.disable())

                // Disable unnecessary request caching.

                .requestCache(cache -> cache.disable())

                // Return HTTP errors instead of redirects.

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(

                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED
                                )
                        )

                        .accessDeniedHandler(
                                (request, response, error) ->

                                        response.sendError(403)
                        )
                )

                // API authorization rules.

                .authorizeHttpRequests(auth -> auth

        // Allow internal error dispatches.

        .dispatcherTypeMatchers(
                DispatcherType.ERROR
        ).permitAll()

        // CORS preflight requests.

        .requestMatchers(
                HttpMethod.OPTIONS,
                "/**"
        ).permitAll()

                        // Public health endpoint.

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/health"
                        ).permitAll()

                        // Authentication endpoints.

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/csrf"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/login"
                        ).permitAll()

                        .requestMatchers(
                                "/api/auth/me",
                                "/api/auth/logout"
                        ).hasRole("ADMIN")

                        // Public service information.

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/services/active"
                        ).permitAll()

                        // Public eligible stylists.

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/stylists/eligible"
                        ).permitAll()

                        // Public availability.

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/availability",
                                "/api/availability/**"
                        ).permitAll()

                        // Public appointment creation.

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/appointments"
                        ).permitAll()

                        // Customer appointment management.
                        // Existing management token validation
                        // remains mandatory.

                        .requestMatchers(
                                HttpMethod.POST,

                                "/api/appointments/*/lookup",

                                "/api/appointments/*/availability",

                                "/api/appointments/*/cancel",

                                "/api/appointments/*/reschedule"

                        ).permitAll()

                        // Public AI chat endpoints.

                        .requestMatchers(
                                HttpMethod.POST,

                                "/api/chat/message",

                                "/api/chat/confirm",

                                "/api/chat/reject",

                                "/api/chat/action-status",

                                "/api/chat/verify-appointment",

                                "/api/chat/recover-credentials"

                        ).permitAll()

                        // Customer human handover.

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/handover"
                        ).permitAll()

                        // Administrator endpoints.

                        .requestMatchers(

                                "/api/admin/**",

                                "/api/services/**",

                                "/api/stylists/**",

                                "/api/schedules/**",

                                "/api/holidays/**",

                                "/api/knowledge/**"

                        ).hasRole("ADMIN")

                        // Everything else is denied.

                        .anyRequest().denyAll()
                )

                // Secure logout.

                .logout(logout -> logout

                        .logoutUrl("/api/auth/logout")

                        .invalidateHttpSession(true)

                        .clearAuthentication(true)

                        .deleteCookies("GLOW_SESSION")

                        .logoutSuccessHandler(
                                (request, response, authentication) ->

                                        response.setStatus(204)
                        )
                );

        return http.build();
    }
}