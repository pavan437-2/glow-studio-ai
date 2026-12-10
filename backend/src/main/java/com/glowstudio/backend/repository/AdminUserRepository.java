package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.AdminUser;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface AdminUserRepository
        extends MongoRepository<AdminUser, String> {

    Optional<AdminUser> findByEmailIgnoreCase(
            String email
    );

    boolean existsByEmailIgnoreCase(
            String email
    );
}