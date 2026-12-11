package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.ReminderStatus;
import com.glowstudio.backend.model.ReminderLanguage;
import com.glowstudio.backend.model.ReminderChannel;

import java.time.Instant;

public record ReminderLogResponse(

        String id,

        String appointmentId,

        String customerName,

        String serviceName,

        String stylistName,

        Instant appointmentStartTime,

        String message,

        ReminderLanguage language,

        ReminderChannel channel,

        ReminderStatus status,

        boolean aiGenerated,

        boolean manuallyEdited,

        String createdBy,

        String sentBy,

        Instant createdAt,

        Instant updatedAt,

        Instant sentAt

) {
}