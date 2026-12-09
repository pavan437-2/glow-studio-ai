package com.glowstudio.backend.dto;

import java.time.Instant;

public record VerifiedAppointmentResponse(

        boolean verified,

        AppointmentDetailsResponse appointment,

        Instant expiresAt,

        String message

) {
}