package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.BookingRequest;
import com.glowstudio.backend.dto.BookingResponse;
import com.glowstudio.backend.dto.ManageBookingRequest;
import com.glowstudio.backend.dto.RescheduleRequest;
import com.glowstudio.backend.dto.RescheduleAvailabilityRequest;
import com.glowstudio.backend.dto.AppointmentDetailsResponse;
import com.glowstudio.backend.dto.AvailableSlot;

import com.glowstudio.backend.service.BookingManager;
import com.glowstudio.backend.service.AppointmentManager;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final BookingManager bookingManager;

    private final AppointmentManager appointmentManager;

    public AppointmentController(

            BookingManager bookingManager,

            AppointmentManager appointmentManager) {

        this.bookingManager = bookingManager;

        this.appointmentManager = appointmentManager;
    }

    // Create appointment

    @PostMapping
    public ResponseEntity<BookingResponse> createAppointment(

            @Valid
            @RequestBody
            BookingRequest request) {

        BookingResponse response =
                bookingManager.bookOnline(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Retrieve appointment

    @PostMapping("/{id}/lookup")
    public AppointmentDetailsResponse getAppointment(

            @PathVariable String id,

            @Valid
            @RequestBody
            ManageBookingRequest request) {

        return appointmentManager.getAppointment(
                id,
                request.managementToken()
        );
    }

    // Retrieve rescheduling availability

    @PostMapping("/{id}/availability")
    public List<AvailableSlot> getAvailability(

            @PathVariable String id,

            @Valid
            @RequestBody
            RescheduleAvailabilityRequest request) {

        return appointmentManager.getAvailability(
                id,
                request.managementToken(),
                request.date()
        );
    }

    // Cancel appointment

    @PostMapping("/{id}/cancel")
    public AppointmentDetailsResponse cancelAppointment(

            @PathVariable String id,

            @Valid
            @RequestBody
            ManageBookingRequest request) {

        return appointmentManager.cancelAppointment(
                id,
                request.managementToken()
        );
    }

    // Reschedule appointment

    @PostMapping("/{id}/reschedule")
    public AppointmentDetailsResponse rescheduleAppointment(

            @PathVariable String id,

            @Valid
            @RequestBody
            RescheduleRequest request) {

        return appointmentManager.rescheduleAppointment(
                id,
                request.managementToken(),
                request.startTime()
        );
    }
}