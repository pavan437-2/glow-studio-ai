package com.glowstudio.backend.security;

import com.glowstudio.backend.model.AdminRole;
import com.glowstudio.backend.model.AdminUser;
import com.glowstudio.backend.repository.AdminUserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

import org.springframework.dao.DuplicateKeyException;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;

@Component
public class AdminAccountInitializer
        implements ApplicationRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    AdminAccountInitializer.class
            );

    private final AdminUserRepository adminUserRepository;

    private final PasswordEncoder passwordEncoder;

    @Value("${admin.bootstrap.enabled:false}")
    private boolean enabled;

    @Value("${admin.bootstrap.name:Anjali}")
    private String adminName;

    @Value("${admin.bootstrap.email:}")
    private String adminEmail;

    @Value("${admin.bootstrap.password:}")
    private String adminPassword;

    public AdminAccountInitializer(

            AdminUserRepository adminUserRepository,

            PasswordEncoder passwordEncoder

    ) {

        this.adminUserRepository =
                adminUserRepository;

        this.passwordEncoder =
                passwordEncoder;
    }

    @Override
    public void run(
            ApplicationArguments args
    ) {

        if (!enabled) {

            return;
        }

        String email = adminEmail
                .trim()
                .toLowerCase(Locale.ROOT);

        if (email.isBlank()
                || !email.matches(
                        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
                )) {

            throw new IllegalStateException(
                    "A valid ADMIN_EMAIL is required"
            );
        }

        if (adminUserRepository
                .existsByEmailIgnoreCase(email)) {

            logger.info(
                    "Administrator account already exists"
            );

            return;
        }

        if (adminName.isBlank()) {

            throw new IllegalStateException(
                    "ADMIN_NAME must not be empty"
            );
        }

        if (adminPassword.length() < 12) {

            throw new IllegalStateException(
                    "ADMIN_PASSWORD must contain "
                    + "at least 12 characters"
            );
        }

        if (adminPassword.getBytes(
                StandardCharsets.UTF_8
        ).length > 72) {

            throw new IllegalStateException(
                    "ADMIN_PASSWORD exceeds BCrypt's "
                    + "72-byte password limit"
            );
        }

        Instant now = Instant.now();

        AdminUser admin = new AdminUser();

        admin.setName(adminName.trim());

        admin.setEmail(email);

        admin.setPasswordHash(
                passwordEncoder.encode(adminPassword)
        );

        admin.setRole(AdminRole.ADMIN);

        admin.setActive(true);

        admin.setCreatedAt(now);

        admin.setUpdatedAt(now);

        try {

            adminUserRepository.insert(admin);

            logger.info(
                    "Initial administrator account created"
            );

        } catch (DuplicateKeyException exception) {

            if (!adminUserRepository
                    .existsByEmailIgnoreCase(email)) {

                throw exception;
            }

            logger.info(
                    "Administrator account already exists"
            );
        }
    }
}