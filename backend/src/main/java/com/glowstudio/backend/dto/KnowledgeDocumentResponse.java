package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.KnowledgeDocument;
import com.glowstudio.backend.model.KnowledgeDocumentType;
import com.glowstudio.backend.model.KnowledgeDocumentStatus;

import java.time.Instant;

public record KnowledgeDocumentResponse(

        String id,

        String title,

        String fileName,

        String contentType,

        KnowledgeDocumentType documentType,

        KnowledgeDocumentStatus status,

        long fileSize,

        int chunkCount,

        String embeddingModel,

        int embeddingDimensions,

        String errorMessage,

        Instant createdAt,

        Instant updatedAt

) {

    public static KnowledgeDocumentResponse from(
            KnowledgeDocument document) {

        return new KnowledgeDocumentResponse(

                document.getId(),

                document.getTitle(),

                document.getFileName(),

                document.getContentType(),

                document.getDocumentType(),

                document.getStatus(),

                document.getFileSize(),

                document.getChunkCount(),

                document.getEmbeddingModel(),

                document.getEmbeddingDimensions(),

                document.getErrorMessage(),

                document.getCreatedAt(),

                document.getUpdatedAt()
        );
    }
}
