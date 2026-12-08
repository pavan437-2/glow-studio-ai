package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.Stylist;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface StylistRepository
        extends MongoRepository<Stylist, String> {

    List<Stylist> findByActiveTrue();

    boolean existsByEmailIgnoreCase(String email);

    List<Stylist> findByActiveTrueAndServiceIdsContaining(
            String serviceId
    );
}