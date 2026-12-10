package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.DayViewSlotStatus;

import java.time.Instant;

public record DayViewSlotResponse(

        Instant startTime,

        Instant endTime,

        DayViewSlotStatus status,

        String appointmentId,

        String reason

) {
}