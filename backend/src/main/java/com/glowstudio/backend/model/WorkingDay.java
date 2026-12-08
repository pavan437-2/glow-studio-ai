package com.glowstudio.backend.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.util.List;

public record WorkingDay(

    @NotNull
    DayOfWeek dayOfWeek,

    @NotNull
    Boolean working,

    String startTime,

    String endTime,

    @NotNull
    List<@NotNull @Valid BreakPeriod> breaks

) {
}