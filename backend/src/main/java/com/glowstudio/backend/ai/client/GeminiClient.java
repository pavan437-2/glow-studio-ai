package com.glowstudio.backend.ai.client;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;

import org.springframework.web.server.ResponseStatusException;

import com.glowstudio.backend.ai.config.GeminiProperties;

@Service
public class GeminiClient {

    private static final Logger log =
            LoggerFactory.getLogger(GeminiClient.class);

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

        long startTime = System.nanoTime();

        log.info(
                "Gemini request started. Model={}",
                properties.model()
        );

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

                log.warn(
                        "Gemini returned an empty response. Model={}",
                        properties.model()
                );

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "AI provider returned an empty response"
                );
            }

            log.info(
                    "Gemini request completed. Model={}, duration={}ms",
                    properties.model(),
                    elapsedMillis(startTime)
            );

            return response;

        } catch (RestClientResponseException exception) {

            int status = exception.getStatusCode().value();

            String retryAfter =
                    exception.getResponseHeaders() == null
                            ? null
                            : exception.getResponseHeaders()
                                    .getFirst("Retry-After");

            log.warn(
                    "Gemini HTTP error. Model={}, status={}, "
                            + "duration={}ms, retryAfter={}",
                    properties.model(),
                    status,
                    elapsedMillis(startTime),
                    retryAfter
            );

            if (status == 429) {

                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "AI assistant is busy. Please try again later."
                );
            }

            if (status == 503 || status == 504) {

                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "AI provider is temporarily unavailable"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "AI provider request failed"
            );

        } catch (ResourceAccessException exception) {

            log.warn(
                    "Gemini connection or timeout error. "
                            + "Model={}, duration={}ms, type={}",
                    properties.model(),
                    elapsedMillis(startTime),
                    exception.getClass().getSimpleName()
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI provider connection is temporarily unavailable"
            );

        } catch (RestClientException exception) {

            log.warn(
                    "Gemini client error. Model={}, "
                            + "duration={}ms, type={}",
                    properties.model(),
                    elapsedMillis(startTime),
                    exception.getClass().getSimpleName()
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI assistant is temporarily unavailable"
            );
        }
    }

    private long elapsedMillis(long startTime) {

        return TimeUnit.NANOSECONDS.toMillis(
                System.nanoTime() - startTime
        );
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