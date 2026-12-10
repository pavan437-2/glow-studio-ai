package com.glowstudio.backend.ai.rag.tool;

import java.util.List;

public record KnowledgeToolResult(

        String status,

        String query,

        boolean found,

        List<KnowledgeEvidence> sources,

        String instruction

) {
}