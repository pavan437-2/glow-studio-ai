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

        Instant expiresAt,

        ActionExecutionResult executionResult

) {

    // Preserve compatibility with existing
    // appointment preparation services.

    public PendingAction(

            String actionId,

            PendingActionType type,

            PendingActionStatus status,

            Map<String, Object> arguments,

            String summary,

            Instant createdAt,

            Instant expiresAt

    ) {

        this(

                actionId,

                type,

                status,

                arguments,

                summary,

                createdAt,

                expiresAt,

                null
        );
    }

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

                expiresAt,

                executionResult
        );
    }

    public PendingAction withExecutionResult(
            ActionExecutionResult result
    ) {

        if (result == null) {

            throw new IllegalArgumentException(
                    "Execution result is required"
            );
        }

        return new PendingAction(

                actionId,

                type,

                PendingActionStatus.CONFIRMED,

                arguments,

                summary,

                createdAt,

                expiresAt,

                result
        );
    }
}