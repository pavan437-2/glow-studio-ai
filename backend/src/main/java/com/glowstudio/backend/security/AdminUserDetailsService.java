package com.glowstudio.backend.security;

import com.glowstudio.backend.model.AdminUser;
import com.glowstudio.backend.repository.AdminUserRepository;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class AdminUserDetailsService
        implements UserDetailsService {

    private final AdminUserRepository adminUserRepository;

    public AdminUserDetailsService(
            AdminUserRepository adminUserRepository
    ) {

        this.adminUserRepository = adminUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(
            String email
    ) throws UsernameNotFoundException {

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        AdminUser admin = adminUserRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Invalid email or password"
                        )
                );

        return User.builder()

                .username(admin.getEmail())

                .password(admin.getPasswordHash())

                .roles(admin.getRole().name())

                .disabled(!admin.isActive())

                .build();
    }
}