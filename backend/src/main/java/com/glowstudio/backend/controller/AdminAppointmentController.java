package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.BookingRequest;
import com.glowstudio.backend.dto.BookingResponse;
import com.glowstudio.backend.dto.DayViewAppointmentResponse;
import com.glowstudio.backend.dto.UpdateAppointmentStatusRequest;

import com.glowstudio.backend.model.BookingSource;

import com.glowstudio.backend.service.BookingManager;
import com.glowstudio.backend.service.AdminAppointmentStatusService;

import jakarta.validation.Valid;

import org.springframework.context.annotation.Profile;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

@Profile("dev")
@RestController
@RequestMapping("/api/admin/appointments")
public class AdminAppointmentController {

    private final BookingManager bookingManager;

    private final AdminAppointmentStatusService
            adminAppointmentStatusService;

    public AdminAppointmentController(

            BookingManager bookingManager,

            AdminAppointmentStatusService
                    adminAppointmentStatusService) {

        this.bookingManager =
                bookingManager;

        this.adminAppointmentStatusService =
                adminAppointmentStatusService;
    }

    // Create walk-in appointment.

    @PostMapping("/walk-in")
    public ResponseEntity<BookingResponse> createWalkIn(

            @Valid
            @RequestBody
            BookingRequest request) {

        BookingResponse response =
                bookingManager.book(

                        request,

                        BookingSource.WALK_IN
                );

        return ResponseEntity

                .status(HttpStatus.CREATED)

                .body(response);
    }

    // Update appointment status.

    @PatchMapping("/{appointmentId}/status")
    public DayViewAppointmentResponse updateStatus(

            @PathVariable String appointmentId,

            @Valid
            @RequestBody
            UpdateAppointmentStatusRequest request) {

        return adminAppointmentStatusService.updateStatus(

                appointmentId,

                request
        );
    }
}