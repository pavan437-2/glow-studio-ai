package com.glowstudio.backend.ai.client;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;

import org.springframework.core.ParameterizedTypeReference;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import org.springframework.web.server.ResponseStatusException;

import com.glowstudio.backend.ai.config.GeminiProperties;

@Service
public class GeminiClient {

    private final RestClient restClient;

    private final GeminiProperties properties;

    public GeminiClient(

            @Qualifier("geminiRestClient")
            RestClient restClient,

            GeminiProperties properties

    ) {

        this.restClient = restClient;
        this.properties = properties;
    }

    public Map<String, Object> generateContent(
            Map<String, Object> request
    ) {

        if (properties.apiKey() == null ||
                properties.apiKey().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI assistant is not configured"
            );
        }

        try {

            Map<String, Object> response = restClient.post()

                    .uri(
                            "/models/{model}:generateContent",
                            properties.model()
                    )

                    .body(request)

                    .retrieve()

                    .body(
                            new ParameterizedTypeReference<
                                    Map<String, Object>>() {
                            }
                    );

            if (response == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "AI provider returned an empty response"
                );
            }

            return response;

        } catch (RestClientResponseException exception) {

            if (exception.getStatusCode().value() == 429) {

                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "AI assistant is busy. Please try again later."
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "AI provider request failed"
            );

        } catch (RestClientException exception) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI assistant is temporarily unavailable"
            );
        }
    }

    public Map<String, Object> generateText(
            String systemPrompt,
            String userMessage
    ) {

        Map<String, Object> request = Map.of(

                "systemInstruction",
                Map.of(
                        "parts",
                        List.of(
                                Map.of("text", systemPrompt)
                        )
                ),

                "contents",
                List.of(
                        Map.of(
                                "role", "user",
                                "parts",
                                List.of(
                                        Map.of("text", userMessage)
                                )
                        )
                ),

                "generationConfig",
                Map.of(
                        "temperature", 0.2,
                        "maxOutputTokens", 2048
                )
        );

        return generateContent(request);
    }
}