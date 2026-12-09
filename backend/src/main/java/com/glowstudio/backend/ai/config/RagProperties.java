package com.glowstudio.backend.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rag")
public record RagProperties(

        int chunkSize,

        int chunkOverlap,

        int topK,

        int numCandidates,

        String vectorIndex

) {

    public RagProperties {

        if (chunkSize <= 0) {

            throw new IllegalArgumentException(
                    "RAG chunk size must be positive"
            );
        }

        if (chunkOverlap < 0
                || chunkOverlap >= chunkSize) {

            throw new IllegalArgumentException(
                    "Invalid RAG chunk overlap"
            );
        }

        if (topK <= 0
                || numCandidates < topK) {

            throw new IllegalArgumentException(
                    "Invalid RAG retrieval configuration"
            );
        }

        if (vectorIndex == null
                || vectorIndex.isBlank()) {

            throw new IllegalArgumentException(
                    "Vector index name is required"
            );
        }
    }
}
