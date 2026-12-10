package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.AppointmentStatus;
import com.glowstudio.backend.model.BookingSource;

import java.math.BigDecimal;
import java.time.Instant;

public record DayViewAppointmentResponse(

        String appointmentId,

        String customerName,

        String customerPhone,

        String customerEmail,

        String serviceId,

        String serviceName,

        String stylistId,

        String stylistName,

        int durationMinutes,

        BigDecimal price,

        Instant startTime,

        Instant endTime,

        AppointmentStatus status,

        BookingSource source,

        String notes

) {
}