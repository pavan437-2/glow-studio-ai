package com.glowstudio.backend.model;

import com.glowstudio.backend.dto.KnowledgeCitation;

import org.springframework.data.annotation.PersistenceCreator;

import java.time.Instant;
import java.util.List;

public record ChatMessage(

        String role,

        String content,

        Instant timestamp,

        List<KnowledgeCitation> citations

) {

    @PersistenceCreator
    public ChatMessage {

        citations = citations == null
                ? List.of()
                : List.copyOf(citations);
    }

    // Backward compatibility with existing messages.

    public ChatMessage(

            String role,

            String content,

            Instant timestamp

    ) {

        this(
                role,
                content,
                timestamp,
                List.of()
        );
    }
}