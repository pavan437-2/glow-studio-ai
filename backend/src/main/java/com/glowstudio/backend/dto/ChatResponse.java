package com.glowstudio.backend.dto;

import java.time.Instant;
import java.util.List;

public record ChatResponse(

        String sessionId,

        String reply,

        List<String> executedTools,

        Instant expiresAt,

        PendingActionResponse pendingAction

) {
}