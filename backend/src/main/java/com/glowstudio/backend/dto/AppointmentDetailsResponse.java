package com.glowstudio.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AppointmentDetailsResponse(

        String appointmentId,

        String customerName,

        String serviceId,

        String serviceName,

        String stylistId,

        String stylistName,

        Instant startTime,

        Instant endTime,

        int durationMinutes,

        BigDecimal price,

        String status,

        String source,

        String message

) {
}