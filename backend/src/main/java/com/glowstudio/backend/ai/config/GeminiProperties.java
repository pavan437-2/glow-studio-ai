package com.glowstudio.backend.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gemini")
public record GeminiProperties(

        String apiKey,

        String model,

        String baseUrl,

        int connectTimeoutSeconds,

        int readTimeoutSeconds,

        String embeddingModel,

        int embeddingDimensions

) {
}