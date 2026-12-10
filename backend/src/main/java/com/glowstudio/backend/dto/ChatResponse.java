package com.glowstudio.backend.dto;

import java.time.Instant;
import java.util.List;

public record ChatResponse(

        String sessionId,

        String reply,

        List<String> executedTools,

        Instant expiresAt,

        PendingActionResponse pendingAction,

        List<KnowledgeCitation> citations,

        HandoverSuggestionResponse handoverSuggestion

) {

    public ChatResponse {

        executedTools = executedTools == null

                ? List.of()

                : List.copyOf(executedTools);

        citations = citations == null

                ? List.of()

                : List.copyOf(citations);
    }

    // Compatibility with existing RAG responses.

    public ChatResponse(

            String sessionId,

            String reply,

            List<String> executedTools,

            Instant expiresAt,

            PendingActionResponse pendingAction,

            List<KnowledgeCitation> citations

    ) {

        this(

                sessionId,

                reply,

                executedTools,

                expiresAt,

                pendingAction,

                citations,

                null
        );
    }

    // Compatibility with older chat responses.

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

                List.of(),

                null
        );
    }
}