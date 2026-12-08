package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.SlotReservation;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import org.springframework.data.mongodb.repository.Query;
public interface SlotReservationRepository
        extends MongoRepository<SlotReservation, String> {

    @Query("{ 'stylistId': ?0, 'slotStart': { '$gte': ?1, '$lt': ?2 } }")
    List<SlotReservation>
        findByStylistIdAndSlotStartGreaterThanEqualAndSlotStartLessThan(
            String stylistId,
            Instant from,
            Instant to
        );

    List<SlotReservation> findByAppointmentId(
            String appointmentId
    );

    void deleteByAppointmentId(
            String appointmentId
    );
}