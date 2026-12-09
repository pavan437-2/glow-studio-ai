package com.glowstudio.backend.controller;

import com.glowstudio.backend.ai.client.GeminiEmbeddingClient;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Profile("dev")
@RestController
@RequestMapping("/api/ai")
public class EmbeddingTestController {

    private final GeminiEmbeddingClient embeddingClient;

    public EmbeddingTestController(

            GeminiEmbeddingClient embeddingClient

    ) {

        this.embeddingClient = embeddingClient;
    }

    public record EmbeddingTestRequest(

            @NotBlank
            @Size(max = 1200)
            String text

    ) {
    }

    @PostMapping("/test-embedding")
    public Map<String, Object> testEmbedding(

            @Valid
            @RequestBody
            EmbeddingTestRequest request

    ) {

        List<Double> vector =
                embeddingClient.embedQuery(
                        request.text()
                );

        return Map.of(

                "success", true,

                "dimensions", vector.size(),

                "preview",

                vector.subList(
                        0,
                        Math.min(10, vector.size())
                )
        );
    }

    public record SimilarityTestRequest(

            @NotBlank
            @Size(max = 1200)
            String document,

            @NotBlank
            @Size(max = 1200)
            String question

    ) {
    }

    @PostMapping("/test-similarity")
    public Map<String, Object> testSimilarity(

            @Valid
            @RequestBody
            SimilarityTestRequest request

    ) {

        List<Double> documentVector =
                embeddingClient.embedDocument(

                        request.document(),

                        "Test Document"
                );

        List<Double> queryVector =
                embeddingClient.embedQuery(
                        request.question()
                );

        double similarity =
                cosineSimilarity(

                        documentVector,

                        queryVector
                );

        return Map.of(

                "success", true,

                "document", request.document(),

                "question", request.question(),

                "similarity", similarity,

                "dimensions", documentVector.size()
        );
    }

    private double cosineSimilarity(

            List<Double> first,

            List<Double> second

    ) {

        if (first.size() != second.size()) {

            throw new IllegalArgumentException(
                    "Vector dimensions do not match"
            );
        }

        double dotProduct = 0.0;

        double firstNorm = 0.0;

        double secondNorm = 0.0;

        for (int i = 0; i < first.size(); i++) {

            double a = first.get(i);

            double b = second.get(i);

            dotProduct += a * b;

            firstNorm += a * a;

            secondNorm += b * b;
        }

        if (firstNorm == 0.0
                || secondNorm == 0.0) {

            return 0.0;
        }

        return Math.max(

                -1.0,

                Math.min(

                        1.0,

                        dotProduct /

                                (
                                    Math.sqrt(firstNorm)

                                    * Math.sqrt(secondNorm)
                                )
                )
        );
    }
}
