package com.glowstudio.backend.exception;

import com.glowstudio.backend.dto.AvailabilityResponse;
import com.glowstudio.backend.dto.AvailableSlot;
import com.glowstudio.backend.dto.BookingConflictResponse;
import com.glowstudio.backend.dto.BookingRequest;

import com.glowstudio.backend.service.AvailabilityManager;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestControllerAdvice
public class BookingExceptionHandler {

    private final AvailabilityManager availabilityManager;

    public BookingExceptionHandler(
            AvailabilityManager availabilityManager) {

        this.availabilityManager =
                availabilityManager;
    }

    @ExceptionHandler(
        BookingConflictException.class
    )
    public ResponseEntity<BookingConflictResponse>
            handleBookingConflict(
                BookingConflictException exception) {

        BookingRequest request =
                exception.getRequest();

        LocalDate date = request.startTime()
                .atZone(
                    AvailabilityManager.SALON_ZONE
                )
                .toLocalDate();

        List<AvailableSlot> availableSlots =
                List.of();

        try {

            AvailabilityResponse availability =
                    availabilityManager.getAvailability(

                        request.serviceId(),

                        request.stylistId(),

                        date
                    );

            availableSlots = availability.slots();

        } catch (ResponseStatusException ignored) {

            // Service, stylist or date may
            // no longer be valid.
        }

        BookingConflictResponse response =
                new BookingConflictResponse(

                    "SLOT_UNAVAILABLE",

                    exception.getMessage(),

                    request.serviceId(),

                    request.stylistId(),

                    date.toString(),

                    availableSlots
                );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(response);
    }
}