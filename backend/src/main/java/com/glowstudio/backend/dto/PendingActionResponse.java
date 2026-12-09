package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.PendingActionStatus;
import com.glowstudio.backend.model.PendingActionType;

import java.time.Instant;

public record PendingActionResponse(

        String actionId,

        PendingActionType type,

        PendingActionStatus status,

        String summary,

        Instant expiresAt

) {
}