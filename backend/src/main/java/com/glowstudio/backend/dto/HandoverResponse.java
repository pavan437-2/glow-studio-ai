package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.HandoverReason;
import com.glowstudio.backend.model.HandoverStatus;

import java.time.Instant;

public record HandoverResponse(

        String id,

        String customerName,

        String customerPhone,

        String customerEmail,

        HandoverReason reason,

        String summary,

        HandoverStatus status,

        String assignedTo,

        String staffNotes,

        Instant createdAt,

        Instant updatedAt,

        Instant resolvedAt

) {
}