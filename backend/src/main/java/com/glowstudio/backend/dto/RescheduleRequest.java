package com.glowstudio.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record RescheduleRequest(

        @NotBlank(
                message = "Management token is required"
        )
        @Size(min = 43, max = 43)
        String managementToken,

        @NotNull(
                message = "New appointment time is required"
        )
        @Future(
                message = "Appointment time must be in the future"
        )
        Instant startTime

) {
}