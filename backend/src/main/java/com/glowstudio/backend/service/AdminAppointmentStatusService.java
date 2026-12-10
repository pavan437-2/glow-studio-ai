package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.DayViewAppointmentResponse;
import com.glowstudio.backend.dto.UpdateAppointmentStatusRequest;

import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.AppointmentStatus;

import com.glowstudio.backend.repository.AppointmentRepository;
import com.glowstudio.backend.repository.SlotReservationRepository;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.mongodb.client.result.UpdateResult;

import java.time.Instant;

@Service
public class AdminAppointmentStatusService {

    private final AppointmentRepository appointmentRepository;

    private final SlotReservationRepository reservationRepository;

    private final MongoTemplate mongoTemplate;

    public AdminAppointmentStatusService(

            AppointmentRepository appointmentRepository,

            SlotReservationRepository reservationRepository,

            MongoTemplate mongoTemplate) {

        this.appointmentRepository =
                appointmentRepository;

        this.reservationRepository =
                reservationRepository;

        this.mongoTemplate =
                mongoTemplate;
    }

    // Update appointment status inside a transaction.

    @Transactional
    public DayViewAppointmentResponse updateStatus(

            String appointmentId,

            UpdateAppointmentStatusRequest request) {

        Appointment appointment =
                appointmentRepository.findById(
                        appointmentId
                ).orElseThrow(() ->
                        new ResponseStatusException(

                                HttpStatus.NOT_FOUND,

                                "Appointment not found"
                        )
                );

        AppointmentStatus currentStatus =
                appointment.getStatus();

        AppointmentStatus requestedStatus =
                request.status();

        if (requestedStatus == null) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Appointment status is required"
            );
        }

        // Return the existing result if the requested
        // final status has already been applied.

        if (currentStatus == requestedStatus

                && currentStatus
                        != AppointmentStatus.CONFIRMED) {

            return mapAppointment(appointment);
        }

        Instant now = Instant.now();

        validateStatusTransition(

                appointment,

                requestedStatus,

                now
        );

        // Conditional update:
        // Ensure the appointment has not changed
        // since it was retrieved.

        Query query = new Query(

                Criteria.where("id")
                        .is(appointmentId)

                        .and("status")
                        .is(AppointmentStatus.CONFIRMED)

                        .and("startTime")
                        .is(appointment.getStartTime())

                        .and("endTime")
                        .is(appointment.getEndTime())

                        .and("updatedAt")
                        .is(appointment.getUpdatedAt())
        );

        Update update = new Update()

                .set("status", requestedStatus)

                .set("updatedAt", now);

        UpdateResult result =
                mongoTemplate.updateFirst(

                        query,

                        update,

                        Appointment.class
                );

        if (result.getMatchedCount() != 1) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Appointment has changed. "
                            + "Please refresh and try again."
            );
        }

        // Release reservations.
        // This operation is part of the same transaction.

        reservationRepository.deleteByAppointmentId(
                appointmentId
        );

        // Update the local object for the response.

        appointment.setStatus(requestedStatus);

        appointment.setUpdatedAt(now);

        return mapAppointment(appointment);
    }

    // Validate allowed status transitions.

    private void validateStatusTransition(

            Appointment appointment,

            AppointmentStatus requestedStatus,

            Instant now) {

        if (appointment.getStatus()
                != AppointmentStatus.CONFIRMED) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Only confirmed appointments "
                            + "can be updated"
            );
        }

        switch (requestedStatus) {

            case COMPLETED -> {

                if (now.isBefore(
                        appointment.getEndTime())) {

                    throw new ResponseStatusException(

                            HttpStatus.CONFLICT,

                            "Appointment cannot be completed "
                                    + "before its scheduled end time"
                    );
                }
            }

            case CANCELLED -> {

                if (!now.isBefore(
                        appointment.getStartTime())) {

                    throw new ResponseStatusException(

                            HttpStatus.CONFLICT,

                            "Appointment cannot be cancelled "
                                    + "after it has started"
                    );
                }
            }

            case NO_SHOW -> {

                if (now.isBefore(
                        appointment.getStartTime())) {

                    throw new ResponseStatusException(

                            HttpStatus.CONFLICT,

                            "Appointment cannot be marked "
                                    + "as no-show before its start time"
                    );
                }
            }

            case CONFIRMED -> {

                throw new ResponseStatusException(

                        HttpStatus.BAD_REQUEST,

                        "Changing an appointment "
                                + "to CONFIRMED is not allowed"
                );
            }
        }
    }

    // Convert appointment to safe admin response.

    private DayViewAppointmentResponse mapAppointment(

            Appointment appointment) {

        return new DayViewAppointmentResponse(

                appointment.getId(),

                appointment.getCustomerName(),

                appointment.getCustomerPhone(),

                appointment.getCustomerEmail(),

                appointment.getServiceId(),

                appointment.getServiceName(),

                appointment.getStylistId(),

                appointment.getStylistName(),

                appointment.getDurationMinutes(),

                appointment.getPrice(),

                appointment.getStartTime(),

                appointment.getEndTime(),

                appointment.getStatus(),

                appointment.getSource(),

                appointment.getNotes()
        );
    }
}