package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.AvailabilityResponse;

import com.glowstudio.backend.service.AvailabilityManager;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/availability")
public class AvailabilityController {

    private final AvailabilityManager availabilityManager;

    public AvailabilityController(
            AvailabilityManager availabilityManager) {

        this.availabilityManager = availabilityManager;
    }

    @GetMapping
    public AvailabilityResponse getAvailability(

            @RequestParam String serviceId,

            @RequestParam String stylistId,

            @RequestParam
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate date) {

        return availabilityManager.getAvailability(
                serviceId,
                stylistId,
                date
        );
    }
}