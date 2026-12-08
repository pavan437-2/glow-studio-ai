package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.BookingRequest;
import com.glowstudio.backend.dto.BookingResponse;

import com.glowstudio.backend.service.BookingManager;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final BookingManager bookingManager;

    public AppointmentController(
            BookingManager bookingManager) {

        this.bookingManager = bookingManager;
    }

    @PostMapping
    public ResponseEntity<BookingResponse>
            createAppointment(

                @Valid
                @RequestBody
                BookingRequest request) {

        BookingResponse response =
                bookingManager.bookOnline(
                    request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}