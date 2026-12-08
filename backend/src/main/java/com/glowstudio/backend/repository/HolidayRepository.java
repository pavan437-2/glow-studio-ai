package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.Holiday;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface HolidayRepository
        extends MongoRepository<Holiday, String> {

    List<Holiday> findByDate(String date);

    List<Holiday> findAllByOrderByDateAsc();

    boolean existsByDateAndStylistId(
            String date,
            String stylistId
    );
}