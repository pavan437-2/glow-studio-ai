package com.glowstudio.backend.ai.client;

import com.glowstudio.backend.ai.config.GeminiProperties;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class GeminiEmbeddingClient {

    private final RestClient restClient;

    private final GeminiProperties properties;

    public GeminiEmbeddingClient(

            @Qualifier("geminiRestClient")
            RestClient restClient,

            GeminiProperties properties

    ) {

        this.restClient = restClient;

        this.properties = properties;
    }

    // Generate embeddings for uploaded documents.

    public List<Double> embedDocument(

            String text,

            String title

    ) {

        return generateEmbedding(

                text,

                "RETRIEVAL_DOCUMENT",

                title
        );
    }

    // Generate embeddings for customer questions.

    public List<Double> embedQuery(
            String question
    ) {

        return generateEmbedding(

                question,

                "RETRIEVAL_QUERY",

                null
        );
    }

    private List<Double> generateEmbedding(

            String text,

            String taskType,

            String title

    ) {

        validateConfiguration();

        if (text == null || text.isBlank()) {

            throw new IllegalArgumentException(
                    "Embedding text cannot be empty"
            );
        }

        // Conservative input guard.
        // Document chunking will enforce smaller chunks.

        if (text.length() > 4000) {

            throw new IllegalArgumentException(
                    "Embedding text is too long"
            );
        }

        Map<String, Object> request =
                new LinkedHashMap<>();

        request.put(

                "content",

                Map.of(

                        "parts",

                        List.of(

                                Map.of(
                                        "text",
                                        text.trim()
                                )
                        )
                )
        );

        request.put(
                "taskType",
                taskType
        );

        request.put(

                "outputDimensionality",

                properties.embeddingDimensions()
        );

        if ("RETRIEVAL_DOCUMENT".equals(taskType)

                && title != null

                && !title.isBlank()) {

            request.put(
                    "title",
                    title.trim()
            );
        }

        try {

            Map<String, Object> response =
                    restClient.post()

                            .uri(

                                    "/models/{model}:embedContent",

                                    properties.embeddingModel()
                            )

                            .body(request)

                            .retrieve()

                            .body(
                                    new ParameterizedTypeReference<
                                            Map<String, Object>
                                            >() {
                                    }
                            );

            return parseEmbedding(response);

        } catch (RestClientResponseException exception) {

            if (exception.getStatusCode().value() == 429) {

                throw new ResponseStatusException(

                        HttpStatus.TOO_MANY_REQUESTS,

                        "Embedding service rate limit exceeded"
                );
            }

            throw new ResponseStatusException(

                    HttpStatus.BAD_GATEWAY,

                    "Embedding service rejected the request"
            );

        } catch (RestClientException exception) {

            throw new ResponseStatusException(

                    HttpStatus.SERVICE_UNAVAILABLE,

                    "Unable to connect to the embedding service"
            );
        }
    }

    private List<Double> parseEmbedding(

            Map<String, Object> response

    ) {

        if (response == null

                || !(response.get("embedding")
                        instanceof Map<?, ?> embedding)) {

            throw invalidEmbedding();
        }

        if (!(embedding.get("values")
                instanceof List<?> values)) {

            throw invalidEmbedding();
        }

        if (values.size()
                != properties.embeddingDimensions()) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_GATEWAY,

                    "Unexpected embedding dimensions"
            );
        }

        List<Double> vector =
                new ArrayList<>(values.size());

        double squaredNorm = 0.0;

        for (Object value : values) {

            if (!(value instanceof Number number)) {

                throw invalidEmbedding();
            }

            double numericValue =
                    number.doubleValue();

            if (!Double.isFinite(numericValue)) {

                throw invalidEmbedding();
            }

            vector.add(numericValue);

            squaredNorm +=
                    numericValue * numericValue;
        }

        if (!Double.isFinite(squaredNorm)
                || squaredNorm <= 0.0) {

            throw invalidEmbedding();
        }

        // Normalize the vector to unit length.

        double norm = Math.sqrt(squaredNorm);

        return vector.stream()

                .map(value -> value / norm)

                .toList();
    }

    private void validateConfiguration() {

        if (properties.apiKey() == null

                || properties.apiKey().isBlank()) {

            throw new ResponseStatusException(

                    HttpStatus.SERVICE_UNAVAILABLE,

                    "Gemini API key is not configured"
            );
        }

        if (!"gemini-embedding-001".equals(
                properties.embeddingModel())) {

            throw new ResponseStatusException(

                    HttpStatus.SERVICE_UNAVAILABLE,

                    "Unsupported embedding model configuration"
            );
        }

        if (properties.embeddingDimensions() <= 0

                || properties.embeddingDimensions() > 3072) {

            throw new ResponseStatusException(

                    HttpStatus.SERVICE_UNAVAILABLE,

                    "Invalid embedding dimensions"
            );
        }
    }

    private ResponseStatusException invalidEmbedding() {

        return new ResponseStatusException(

                HttpStatus.BAD_GATEWAY,

                "Invalid response from embedding service"
        );
    }
}