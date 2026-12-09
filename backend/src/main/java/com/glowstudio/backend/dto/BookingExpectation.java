package com.glowstudio.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record BookingExpectation(

        BigDecimal price,

        int durationMinutes,

        Instant endTime

) {
}