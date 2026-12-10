package com.glowstudio.backend.ai.rag.tool;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class KnowledgeEvidenceRegistry {

    private final Map<String, KnowledgeEvidence> evidence =
            new LinkedHashMap<>();

    public KnowledgeToolResult register(
            KnowledgeToolResult result
    ) {

        List<KnowledgeEvidence> registered =
                new ArrayList<>();

        if (result.sources() == null) {

            return new KnowledgeToolResult(

                    result.status(),

                    result.query(),

                    false,

                    List.of(),

                    result.instruction()
            );
        }

        for (KnowledgeEvidence source : result.sources()) {

            if (source.chunkId() == null
                    || source.chunkId().isBlank()) {

                continue;
            }

            KnowledgeEvidence existing =
                    evidence.get(source.chunkId());

            if (existing == null) {

                String sourceId =
                        "S" + (evidence.size() + 1);

                existing = new KnowledgeEvidence(

                        sourceId,

                        source.documentId(),

                        source.chunkId(),

                        source.title(),

                        source.fileName(),

                        source.pageNumber(),

                        source.content(),

                        source.score()
                );

                evidence.put(
                        source.chunkId(),
                        existing
                );
            }

            registered.add(existing);
        }

        return new KnowledgeToolResult(

                result.status(),

                result.query(),

                !registered.isEmpty(),

                List.copyOf(registered),

                result.instruction()
        );
    }

    // Supports the Map returned by BookingToolExecutor.

    public Map<String, Object> registerToolResponse(

            String toolName,

            Map<String, Object> toolResponse,

            ObjectMapper objectMapper

    ) {

        if (!"search_knowledge".equals(toolName)
                || toolResponse == null) {

            return toolResponse;
        }

        if (!toolResponse.containsKey("sources")) {

            return toolResponse;
        }

        KnowledgeToolResult knowledgeResult =
                objectMapper.convertValue(

                        toolResponse,

                        KnowledgeToolResult.class
                );

        KnowledgeToolResult registeredResult =
                register(knowledgeResult);

        return objectMapper.convertValue(

                registeredResult,

                new TypeReference<Map<String, Object>>() {}
        );
    }

    public List<KnowledgeEvidence> getAll() {

        return List.copyOf(evidence.values());
    }

    public boolean isEmpty() {

        return evidence.isEmpty();
    }

    public int size() {

        return evidence.size();
    }
}