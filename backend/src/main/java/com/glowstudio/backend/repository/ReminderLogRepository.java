package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.ReminderLog;
import com.glowstudio.backend.model.ReminderStatus;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ReminderLogRepository
        extends MongoRepository<ReminderLog, String> {

    List<ReminderLog>
        findAllByOrderByCreatedAtDesc();


    List<ReminderLog>
        findByAppointmentIdOrderByCreatedAtDesc(
                String appointmentId
        );


    List<ReminderLog>
        findByStatusOrderByCreatedAtDesc(
                ReminderStatus status
        );


    Optional<ReminderLog>
        findFirstByAppointmentIdAndStatusOrderByCreatedAtDesc(
                String appointmentId,
                ReminderStatus status
        );


    long countByStatus(
            ReminderStatus status
    );
}