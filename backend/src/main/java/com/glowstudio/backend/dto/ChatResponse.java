package com.glowstudio.backend.dto;

import java.time.Instant;
import java.util.List;

public record ChatResponse(

        String sessionId,

        String reply,

        List<String> executedTools,

        Instant expiresAt,

        PendingActionResponse pendingAction,

        List<KnowledgeCitation> citations

) {

    public ChatResponse {

        executedTools = executedTools == null
                ? List.of()
                : List.copyOf(executedTools);

        citations = citations == null
                ? List.of()
                : List.copyOf(citations);
    }

    // Backward compatibility with existing chat responses.

    public ChatResponse(

            String sessionId,

            String reply,

            List<String> executedTools,

            Instant expiresAt,

            PendingActionResponse pendingAction

    ) {

        this(
                sessionId,
                reply,
                executedTools,
                expiresAt,
                pendingAction,
                List.of()
        );
    }
}