package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.Appointment;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.Instant;
import java.util.List;

public interface AppointmentRepository
        extends MongoRepository<Appointment, String> {

    List<Appointment> findByStylistId(
            String stylistId
    );


    // Retrieve appointments within a date range.

    @Query(
            value = "{ 'startTime': { '$gte': ?0, '$lt': ?1 } }",
            sort = "{ 'startTime': 1 }"
    )
    List<Appointment>
        findByStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
            Instant from,
            Instant to
        );


    List<Appointment>
        findByCustomerPhoneOrderByStartTimeDesc(
            String customerPhone
        );


    // Retrieve appointments overlapping the selected day.

    List<Appointment>
        findByStartTimeLessThanAndEndTimeGreaterThanOrderByStartTimeAsc(
            Instant dayEnd,
            Instant dayStart
        );
}