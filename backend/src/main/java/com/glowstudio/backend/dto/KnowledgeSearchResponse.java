package com.glowstudio.backend.dto;

import com.glowstudio.backend.ai.rag.retrieval.RetrievedKnowledge;

import java.util.List;

public record KnowledgeSearchResponse(

        String query,

        boolean found,

        int resultCount,

        List<RetrievedKnowledge> results,

        String message

) {
}