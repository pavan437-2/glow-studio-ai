package com.glowstudio.backend.dto;

import java.time.Instant;

public record ReminderAppointmentResponse(

        String appointmentId,

        String customerName,

        String customerPhone,

        String customerEmail,

        String serviceName,

        String stylistName,

        Instant startTime,

        Instant endTime,

        boolean draftExists,

        boolean reminderMarkedSent

) {
}