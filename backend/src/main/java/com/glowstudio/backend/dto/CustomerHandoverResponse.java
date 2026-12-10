package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.HandoverStatus;

import java.time.Instant;

public record CustomerHandoverResponse(

        String requestId,

        HandoverStatus status,

        boolean alreadyExists,

        String message,

        Instant createdAt

) {
}