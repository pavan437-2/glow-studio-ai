package com.glowstudio.backend.model;

import jakarta.validation.constraints.NotBlank;

public record BreakPeriod(

    @NotBlank
    String startTime,

    @NotBlank
    String endTime

) {
}