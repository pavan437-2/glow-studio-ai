package com.glowstudio.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VerifyChatAppointmentRequest(

        @NotBlank(
                message = "Session ID is required"
        )
        @Pattern(
                regexp = "^[A-Za-z0-9_-]{43}$",
                message = "Invalid session ID"
        )
        String sessionId,

        @NotBlank(
                message = "Appointment ID is required"
        )
        @Size(
                max = 100,
                message = "Invalid appointment ID"
        )
        String appointmentId,

        @NotBlank(
                message = "Management token is required"
        )
        @Pattern(
                regexp = "^[A-Za-z0-9_-]{43}$",
                message = "Invalid management token"
        )
        String managementToken

) {

    // Prevent accidental credential exposure
    // through logging of this request object.

    @Override
    public String toString() {

        return "VerifyChatAppointmentRequest[REDACTED]";
    }
}