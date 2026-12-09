package com.glowstudio.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RescheduleAvailabilityRequest(

        @NotBlank
        @Size(min = 43, max = 43)
        String managementToken,

        @NotNull
        LocalDate date

) {
}