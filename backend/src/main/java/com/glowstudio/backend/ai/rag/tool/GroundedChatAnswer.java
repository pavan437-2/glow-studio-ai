package com.glowstudio.backend.ai.rag.tool;

import com.glowstudio.backend.dto.KnowledgeCitation;

import java.util.List;

public record GroundedChatAnswer(

        String reply,

        List<KnowledgeCitation> citations,

        boolean citationValidationPassed

) {
}