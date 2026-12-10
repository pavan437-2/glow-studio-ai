package com.glowstudio.backend.ai.rag.retrieval;

import com.glowstudio.backend.dto.KnowledgeSearchResponse;
import com.glowstudio.backend.model.KnowledgeDocumentType;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KnowledgeRetrievalService {

    private final KnowledgeVectorSearchService
            vectorSearchService;

    public KnowledgeRetrievalService(

            KnowledgeVectorSearchService vectorSearchService

    ) {

        this.vectorSearchService = vectorSearchService;
    }

    public KnowledgeSearchResponse search(
            String query) {

        return search(query, null);
    }

    public KnowledgeSearchResponse search(

            String query,

            KnowledgeDocumentType documentType

    ) {

        List<RetrievedKnowledge> results =
                vectorSearchService.search(

                        query,

                        documentType
                );

        if (results.isEmpty()) {

            return new KnowledgeSearchResponse(

                    query,

                    false,

                    0,

                    List.of(),

                    "No relevant knowledge was found"
            );
        }

        return new KnowledgeSearchResponse(

                query,

                true,

                results.size(),

                results,

                "Relevant knowledge retrieved successfully"
        );
    }
}