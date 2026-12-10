package com.glowstudio.backend.ai.rag.retrieval;

import com.glowstudio.backend.ai.client.GeminiEmbeddingClient;
import com.glowstudio.backend.ai.config.GeminiProperties;

import com.glowstudio.backend.model.KnowledgeDocumentType;
import com.glowstudio.backend.model.KnowledgeDocumentStatus;

import com.glowstudio.backend.repository.KnowledgeDocumentRepository;

import org.bson.Document;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class KnowledgeVectorSearchService {

    private final MongoTemplate mongoTemplate;

    private final GeminiEmbeddingClient embeddingClient;

    private final GeminiProperties geminiProperties;

    private final KnowledgeDocumentRepository
            documentRepository;

    private final String indexName;

    private final int topK;

    private final int numCandidates;

    private final double minScore;

    public KnowledgeVectorSearchService(

            MongoTemplate mongoTemplate,

            GeminiEmbeddingClient embeddingClient,

            GeminiProperties geminiProperties,

            KnowledgeDocumentRepository documentRepository,

            @Value("${rag.vector-index-name:knowledge_vector_index}")
            String indexName,

            @Value("${rag.top-k:5}")
            int topK,

            @Value("${rag.num-candidates:100}")
            int numCandidates,

            @Value("${rag.min-score:0.65}")
            double minScore

    ) {

        if (topK < 1 || topK > 20

                || numCandidates < topK * 3

                || numCandidates > 10000

                || !Double.isFinite(minScore)

                || minScore < 0

                || minScore > 1) {

            throw new IllegalArgumentException(
                    "Invalid RAG search configuration"
            );
        }

        this.mongoTemplate = mongoTemplate;

        this.embeddingClient = embeddingClient;

        this.geminiProperties = geminiProperties;

        this.documentRepository = documentRepository;

        this.indexName = indexName;

        this.topK = topK;

        this.numCandidates = numCandidates;

        this.minScore = minScore;
    }

    public List<RetrievedKnowledge> search(
            String query) {

        return search(query, null);
    }

    public List<RetrievedKnowledge> search(

            String query,

            KnowledgeDocumentType documentType

    ) {

        validateQuery(query);

        // Convert the customer question into a vector.

        List<Double> queryVector =
                embeddingClient.embedQuery(
                        query.trim()
                );

        validateVector(queryVector);

        // Filter incompatible or inactive chunks.

        Document filter = new Document(
                "active", true
        )

                .append(
                        "embeddingModel",
                        geminiProperties.embeddingModel()
                )

                .append(
                        "embeddingDimensions",
                        geminiProperties.embeddingDimensions()
                );

        if (documentType != null) {

            filter.append(
                    "documentType",
                    documentType.name()
            );
        }

        // Construct the Atlas Vector Search stage.

        Document vectorSearch = new Document(

                "$vectorSearch",

                new Document("index", indexName)

                        .append(
                                "path",
                                "embedding"
                        )

                        .append(
                                "queryVector",
                                queryVector
                        )

                        .append(
                                "numCandidates",
                                numCandidates
                        )

                        .append(
                                "limit",
                                topK * 3
                        )

                        .append(
                                "filter",
                                filter
                        )
        );

        // Return text, metadata and similarity score.
        // Do not return the embedding array.

        Document project = new Document(

                "$project",

                new Document("_id", 1)

                        .append("documentId", 1)

                        .append("chunkIndex", 1)

                        .append("content", 1)

                        .append("sourceTitle", 1)

                        .append("sourceFileName", 1)

                        .append("documentType", 1)

                        .append("pageNumber", 1)

                        .append(

                                "score",

                                new Document(
                                        "$meta",
                                        "vectorSearchScore"
                                )
                        )
        );

        Document matchScore = new Document(

                "$match",

                new Document(

                        "score",

                        new Document(
                                "$gte",
                                minScore
                        )
                )
        );

        List<Document> pipeline = List.of(

                vectorSearch,

                project,

                matchScore
        );

        List<Document> rawResults;

        try {

            rawResults = mongoTemplate

                    .getCollection("knowledge_chunks")

                    .aggregate(pipeline)

                    .into(new ArrayList<>());

        } catch (RuntimeException exception) {

            throw new ResponseStatusException(

                    HttpStatus.SERVICE_UNAVAILABLE,

                    "Knowledge search is temporarily unavailable",

                    exception
            );
        }

        return mapResults(rawResults);
    }

    private List<RetrievedKnowledge> mapResults(
            List<Document> rawResults) {

        List<RetrievedKnowledge> results =
                new ArrayList<>();

        Map<String, Boolean> readyDocuments =
                new HashMap<>();

        for (Document result : rawResults) {

            String documentId =
                    result.getString("documentId");

            if (documentId == null) {

                continue;
            }

            // Atlas Search indexes update asynchronously.
            // Verify the parent document in MongoDB.

            boolean ready = readyDocuments.computeIfAbsent(

                    documentId,

                    this::isDocumentReady
            );

            if (!ready) {

                continue;
            }

            Object scoreValue = result.get("score");

            if (!(scoreValue instanceof Number score)) {

                continue;
            }

            String content =
                    result.getString("content");

            if (content == null || content.isBlank()) {

                continue;
            }

            Object rawId = result.get("_id");

            if (rawId == null) {

                continue;
            }

            results.add(

                    new RetrievedKnowledge(

                            rawId.toString(),

                            documentId,

                            result.getInteger(
                                    "chunkIndex",
                                    0
                            ),

                            content,

                            result.getString(
                                    "sourceTitle"
                            ),

                            result.getString(
                                    "sourceFileName"
                            ),

                            KnowledgeDocumentType.valueOf(

                                    result.getString(
                                            "documentType"
                                    )
                            ),

                            result.getInteger(
                                    "pageNumber"
                            ),

                            score.doubleValue()
                    )
            );

            if (results.size() >= topK) {

                break;
            }
        }

        return List.copyOf(results);
    }

    private boolean isDocumentReady(
            String documentId) {

        return documentRepository.findById(documentId)

                .map(document ->

                        document.getStatus()
                                == KnowledgeDocumentStatus.READY

                        && geminiProperties.embeddingModel()
                                .equals(
                                        document.getEmbeddingModel()
                                )

                        && document.getEmbeddingDimensions()
                                == geminiProperties.embeddingDimensions()
                )

                .orElse(false);
    }

    private void validateQuery(String query) {

        if (query == null

                || query.isBlank()

                || query.trim().length() > 1000) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Search query must contain 1 to 1000 characters"
            );
        }
    }

    private void validateVector(
            List<Double> vector) {

        if (vector == null

                || vector.size()
                        != geminiProperties.embeddingDimensions()) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_GATEWAY,

                    "Invalid query embedding dimensions"
            );
        }

        boolean nonZero = false;

        for (Double value : vector) {

            if (value == null

                    || !Double.isFinite(value)) {

                throw new ResponseStatusException(

                        HttpStatus.BAD_GATEWAY,

                        "Invalid query embedding"
                );
            }

            if (value != 0.0) {

                nonZero = true;
            }
        }

        if (!nonZero) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_GATEWAY,

                    "Query embedding cannot be a zero vector"
            );
        }
    }
}