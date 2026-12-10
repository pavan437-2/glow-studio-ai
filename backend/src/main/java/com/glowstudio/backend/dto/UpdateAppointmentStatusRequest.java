package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.AppointmentStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateAppointmentStatusRequest(

        @NotNull(
                message = "Appointment status is required"
        )
        AppointmentStatus status

) {
}