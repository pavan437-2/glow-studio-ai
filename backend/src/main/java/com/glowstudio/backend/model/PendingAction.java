package com.glowstudio.backend.model;

import java.time.Instant;
import java.util.Map;

public record PendingAction(

        String actionId,

        PendingActionType type,

        PendingActionStatus status,

        Map<String, Object> arguments,

        String summary,

        Instant createdAt,

        Instant expiresAt

) {

    public PendingAction withStatus(
            PendingActionStatus newStatus
    ) {

        return new PendingAction(

                actionId,

                type,

                newStatus,

                arguments,

                summary,

                createdAt,

                expiresAt
        );
    }
}