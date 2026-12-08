package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.WorkingDay;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ScheduleRequest(

    @NotNull(message = "Weekly schedule is required")

    @Size(
        min = 7,
        max = 7,
        message = "Schedule must contain exactly seven days"
    )

    List<@NotNull @Valid WorkingDay> weeklySchedule

) {
}