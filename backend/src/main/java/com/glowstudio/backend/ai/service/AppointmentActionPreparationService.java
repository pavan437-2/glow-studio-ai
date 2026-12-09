package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.dto.AvailableSlot;

import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.AppointmentStatus;
import com.glowstudio.backend.model.ChatSession;
import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.PendingActionStatus;
import com.glowstudio.backend.model.PendingActionType;
import com.glowstudio.backend.model.VerifiedAppointment;

import com.glowstudio.backend.service.AvailabilityManager;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AppointmentActionPreparationService {

    private static final Duration ACTION_DURATION =
            Duration.ofMinutes(5);

    private final SecureRandom secureRandom =
            new SecureRandom();

    private final ChatAppointmentAccessService accessService;

    private final AvailabilityManager availabilityManager;

    public AppointmentActionPreparationService(

            ChatAppointmentAccessService accessService,

            AvailabilityManager availabilityManager

    ) {

        this.accessService = accessService;

        this.availabilityManager = availabilityManager;
    }

    // Retrieve authorized appointment.

    public Appointment getVerifiedAppointment(
            VerifiedAppointment verified
    ) {

        if (verified == null) {

            throw new ResponseStatusException(

                    HttpStatus.FORBIDDEN,

                    "Please verify your appointment first"
            );
        }

        // Internal authorization context only.
        // Never save this temporary object to MongoDB.

        ChatSession authorizationContext =
                new ChatSession();

        authorizationContext.setVerifiedAppointment(
                verified
        );

        authorizationContext.setExpiresAt(
                verified.expiresAt()
        );

        return accessService.requireVerifiedAppointment(
                authorizationContext
        );
    }

    // Retrieve alternative available slots.

    public List<AvailableSlot> getRescheduleAvailability(

            VerifiedAppointment verified,

            LocalDate date

    ) {

        Appointment appointment =
                getVerifiedAppointment(verified);

        validateModifiable(appointment);

        return availabilityManager.getRescheduleSlots(

                appointment,

                date
        );
    }

    // Prepare appointment cancellation.

    public PendingAction prepareCancellation(
            VerifiedAppointment verified
    ) {

        Appointment appointment =
                getVerifiedAppointment(verified);

        validateModifiable(appointment);

        Map<String, Object> arguments =
                buildOriginalArguments(appointment);

        String summary = """
                Cancel appointment

                Service: %s
                Stylist: %s
                Date and time: %s
                End time: %s
                Price: INR %s

                Confirming will cancel this appointment
                and release its reserved time slots.
                """.formatted(

                appointment.getServiceName(),

                appointment.getStylistName(),

                formatDateTime(
                        appointment.getStartTime()
                ),

                formatDateTime(
                        appointment.getEndTime()
                ),

                appointment.getPrice().toPlainString()
        );

        return buildPendingAction(

                PendingActionType.CANCEL_BOOKING,

                arguments,

                summary,

                verified
        );
    }

    // Prepare appointment rescheduling.

    public PendingAction prepareReschedule(

            VerifiedAppointment verified,

            Instant newStartTime

    ) {

        Appointment appointment =
                getVerifiedAppointment(verified);

        validateModifiable(appointment);

        if (newStartTime == null

                || !newStartTime.isAfter(Instant.now())) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "New appointment time must be in the future"
            );
        }

        if (appointment.getStartTime()
                .equals(newStartTime)) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Please select a different appointment time"
            );
        }

        LocalDate date =
                newStartTime.atZone(

                        AvailabilityManager.SALON_ZONE

                ).toLocalDate();

        List<AvailableSlot> slots =
                availabilityManager.getRescheduleSlots(

                        appointment,

                        date
                );

        AvailableSlot selectedSlot =
                slots.stream()

                .filter(slot ->

                        slot.startTime()
                                .equals(newStartTime)
                )

                .findFirst()

                .orElseThrow(() ->
                        new ResponseStatusException(

                                HttpStatus.CONFLICT,

                                "Requested slot is unavailable"
                        )
                );

        Map<String, Object> arguments =
                buildOriginalArguments(appointment);

        arguments.put(

                "newStartTime",

                selectedSlot.startTime().toString()
        );

        arguments.put(

                "newEndTime",

                selectedSlot.endTime().toString()
        );

        String summary = """
                Reschedule appointment

                Service: %s
                Stylist: %s

                Current time: %s
                Current end time: %s

                New time: %s
                New end time: %s

                Duration: %d minutes
                Price: INR %s

                Confirming will move your appointment
                to the new selected time.
                """.formatted(

                appointment.getServiceName(),

                appointment.getStylistName(),

                formatDateTime(
                        appointment.getStartTime()
                ),

                formatDateTime(
                        appointment.getEndTime()
                ),

                formatDateTime(
                        selectedSlot.startTime()
                ),

                formatDateTime(
                        selectedSlot.endTime()
                ),

                appointment.getDurationMinutes(),

                appointment.getPrice().toPlainString()
        );

        return buildPendingAction(

                PendingActionType.RESCHEDULE_BOOKING,

                arguments,

                summary,

                verified
        );
    }

    // Store original appointment details
    // for stale confirmation protection.

    private Map<String, Object> buildOriginalArguments(
            Appointment appointment
    ) {

        Map<String, Object> arguments =
                new LinkedHashMap<>();

        arguments.put(

                "appointmentId",

                appointment.getId()
        );

        arguments.put(

                "originalStartTime",

                appointment.getStartTime().toString()
        );

        arguments.put(

                "originalEndTime",

                appointment.getEndTime().toString()
        );

        arguments.put(

                "originalUpdatedAt",

                appointment.getUpdatedAt().toString()
        );

        return arguments;
    }

    private PendingAction buildPendingAction(

            PendingActionType type,

            Map<String, Object> arguments,

            String summary,

            VerifiedAppointment verified

    ) {

        Instant now = Instant.now();

        Instant expiresAt =
                now.plus(ACTION_DURATION);

        // Pending action cannot outlive
        // appointment authorization.

        if (verified.expiresAt()
                .isBefore(expiresAt)) {

            expiresAt = verified.expiresAt();
        }

        if (!expiresAt.isAfter(now)) {

            throw new ResponseStatusException(

                    HttpStatus.FORBIDDEN,

                    "Appointment verification has expired"
            );
        }

        return new PendingAction(

                generateActionId(),

                type,

                PendingActionStatus.PENDING,

                arguments,

                summary,

                now,

                expiresAt
        );
    }

    private void validateModifiable(
            Appointment appointment
    ) {

        if (appointment.getStatus()
                != AppointmentStatus.CONFIRMED) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Only confirmed appointments can be modified"
            );
        }

        if (!appointment.getStartTime()
                .isAfter(Instant.now())) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Past or started appointments cannot be modified"
            );
        }
    }

    private String formatDateTime(
            Instant instant
    ) {

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern(

                        "dd MMM yyyy, hh:mm a",

                        Locale.ENGLISH
                );

        return instant.atZone(

                AvailabilityManager.SALON_ZONE

        ).format(formatter) + " IST";
    }

    private String generateActionId() {

        byte[] bytes = new byte[32];

        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()

                .withoutPadding()

                .encodeToString(bytes);
    }
}