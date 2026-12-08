package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.SalonService;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface SalonServiceRepository
        extends MongoRepository<SalonService, String> {

    List<SalonService> findByActiveTrue();

    boolean existsByNameIgnoreCase(String name);
}