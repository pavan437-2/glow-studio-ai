package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.dto.AvailabilityResponse;
import com.glowstudio.backend.dto.AvailableSlot;
import com.glowstudio.backend.dto.BookingRequest;
import com.glowstudio.backend.dto.PendingActionResponse;

import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.PendingActionStatus;
import com.glowstudio.backend.model.PendingActionType;

import com.glowstudio.backend.service.AvailabilityManager;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class PendingActionManager {

    private static final Duration ACTION_DURATION =
            Duration.ofMinutes(5);

    private static final ZoneId SALON_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final SecureRandom secureRandom =
            new SecureRandom();

    private final AvailabilityManager availabilityManager;

    private final Validator validator;

    public PendingActionManager(
            AvailabilityManager availabilityManager,
            Validator validator
    ) {

        this.availabilityManager = availabilityManager;

        this.validator = validator;
    }

    public PendingAction prepareBooking(
            BookingRequest request
    ) {

        validateBookingRequest(request);

        LocalDate appointmentDate =
                request.startTime()
                        .atZone(SALON_ZONE)
                        .toLocalDate();

        // Retrieve live availability.

        AvailabilityResponse availability =
                availabilityManager.getAvailability(
                        request.serviceId(),
                        request.stylistId(),
                        appointmentDate
                );

        // Check whether the exact requested slot exists.

        AvailableSlot selectedSlot =
                availability.slots()
                        .stream()
                        .filter(slot ->
                                slot.startTime().equals(
                                        request.startTime()
                                )
                        )
                        .findFirst()
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Selected slot is no longer available"
                                )
                        );

        // Store validated booking arguments.

        Map<String, Object> arguments =
                new LinkedHashMap<>();

        arguments.put(
                "customerName",
                request.customerName()
        );

        arguments.put(
                "customerPhone",
                request.customerPhone()
        );

        arguments.put(
                "customerEmail",
                request.customerEmail()
        );

        arguments.put(
                "serviceId",
                request.serviceId()
        );

        arguments.put(
                "stylistId",
                request.stylistId()
        );

        arguments.put(
                "startTime",
                selectedSlot.startTime().toString()
        );

        arguments.put(
                "notes",
                request.notes()
        );

        // Store the displayed appointment details
        // for revalidation during confirmation.

        arguments.put(
                "serviceName",
                availability.serviceName()
        );

        arguments.put(
                "stylistName",
                availability.stylistName()
        );

        arguments.put(
                "durationMinutes",
                availability.durationMinutes()
        );

        arguments.put(
                "price",
                availability.price().toPlainString()
        );

        arguments.put(
                "endTime",
                selectedSlot.endTime().toString()
        );

        // Build the confirmation summary on the server.

        String summary = buildBookingSummary(
                request,
                availability,
                selectedSlot
        );

        Instant now = Instant.now();

        return new PendingAction(
                generateActionId(),
                PendingActionType.CREATE_BOOKING,
                PendingActionStatus.PENDING,
                arguments,
                summary,
                now,
                now.plus(ACTION_DURATION)
        );
    }

    private void validateBookingRequest(
            BookingRequest request
    ) {

        Set<ConstraintViolation<BookingRequest>> violations =
                validator.validate(request);

        if (!violations.isEmpty()) {

            String message =
                    violations.stream()
                            .map(violation ->
                                    violation.getPropertyPath()
                                            + ": "
                                            + violation.getMessage()
                            )
                            .sorted()
                            .findFirst()
                            .orElse("Invalid booking details");

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    message
            );
        }
    }

    private String buildBookingSummary(
            BookingRequest request,
            AvailabilityResponse availability,
            AvailableSlot selectedSlot
    ) {

        DateTimeFormatter dateFormatter =
                DateTimeFormatter.ofPattern(
                        "dd MMMM yyyy",
                        Locale.ENGLISH
                );

        DateTimeFormatter timeFormatter =
                DateTimeFormatter.ofPattern(
                        "hh:mm a",
                        Locale.ENGLISH
                );

        String date =
                selectedSlot.startTime()
                        .atZone(SALON_ZONE)
                        .format(dateFormatter);

        String startTime =
                selectedSlot.startTime()
                        .atZone(SALON_ZONE)
                        .format(timeFormatter);

        String endTime =
                selectedSlot.endTime()
                        .atZone(SALON_ZONE)
                        .format(timeFormatter);

        return """
                Customer: %s
                Service: %s
                Stylist: %s
                Date: %s
                Time: %s - %s
                Duration: %d minutes
                Price: INR %s
                """.formatted(
                request.customerName(),
                availability.serviceName(),
                availability.stylistName(),
                date,
                startTime,
                endTime,
                availability.durationMinutes(),
                availability.price().toPlainString()
        );
    }

    public PendingActionResponse toResponse(
            PendingAction action
    ) {

        if (action == null) {

            return null;
        }

        PendingActionStatus status = action.status();

        if (status == PendingActionStatus.PENDING
                && !action.expiresAt().isAfter(Instant.now())) {

            status = PendingActionStatus.EXPIRED;
        }

        return new PendingActionResponse(
                action.actionId(),
                action.type(),
                status,
                action.summary(),
                action.expiresAt()
        );
    }

    private String generateActionId() {

        byte[] bytes = new byte[32];

        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }
}