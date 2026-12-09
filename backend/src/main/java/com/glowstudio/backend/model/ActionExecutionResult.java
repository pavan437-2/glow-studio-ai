package com.glowstudio.backend.model;

import com.glowstudio.backend.dto.AppointmentDetailsResponse;

import java.time.Instant;

public record ActionExecutionResult(

        String appointmentId,

        AppointmentDetailsResponse appointment,

        Instant completedAt

) {
}