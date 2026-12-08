package com.glowstudio.backend.dto;

import java.time.Instant;

public record AvailableSlot(

    Instant startTime,

    Instant endTime,

    String localStartTime,

    String localEndTime

) {
}