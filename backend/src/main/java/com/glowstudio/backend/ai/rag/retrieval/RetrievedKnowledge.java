package com.glowstudio.backend.ai.rag.retrieval;

import com.glowstudio.backend.model.KnowledgeDocumentType;

public record RetrievedKnowledge(

        String chunkId,

        String documentId,

        int chunkIndex,

        String content,

        String sourceTitle,

        String sourceFileName,

        KnowledgeDocumentType documentType,

        Integer pageNumber,

        double score

) {
}