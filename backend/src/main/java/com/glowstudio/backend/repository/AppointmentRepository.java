package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.Appointment;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface AppointmentRepository
        extends MongoRepository<Appointment, String> {

    List<Appointment> findByStylistId(
            String stylistId
    );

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