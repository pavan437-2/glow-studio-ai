package com.glowstudio.backend.ai.rag.tool;

public record KnowledgeEvidence(

        String sourceId,

        String documentId,

        String chunkId,

        String title,

        String fileName,

        Integer pageNumber,

        String content,

        double score

) {
}