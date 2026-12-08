package com.glowstudio.backend.dto;

import jakarta.validation.constraints.*;

import java.time.Instant;

public record BookingRequest(

    @NotBlank(message = "Customer name is required")
    @Size(max = 100)
    String customerName,

    @NotBlank(message = "Phone number is required")
    @Pattern(
        regexp = "^[+]?[0-9]{10,15}$",
        message = "Enter a valid phone number"
    )
    String customerPhone,

    @Email(message = "Invalid email address")
    @Size(max = 150)
    String customerEmail,

    @NotBlank(message = "Service ID is required")
    String serviceId,

    @NotBlank(message = "Stylist ID is required")
    String stylistId,

    @NotNull(message = "Appointment start time is required")
    @Future(message = "Appointment must be in the future")
    Instant startTime,

    @Size(max = 500)
    String notes

) {
}