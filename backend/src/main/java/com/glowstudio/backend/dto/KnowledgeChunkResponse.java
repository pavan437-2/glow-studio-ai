package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.KnowledgeChunk;

public record KnowledgeChunkResponse(

        String id,

        String documentId,

        int chunkIndex,

        String content,

        String sourceTitle,

        Integer pageNumber,

        boolean active

) {

    public static KnowledgeChunkResponse from(
            KnowledgeChunk chunk) {

        return new KnowledgeChunkResponse(

                chunk.getId(),

                chunk.getDocumentId(),

                chunk.getChunkIndex(),

                chunk.getContent(),

                chunk.getSourceTitle(),

                chunk.getPageNumber(),

                chunk.isActive()
        );
    }
}