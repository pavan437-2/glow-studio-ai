package com.glowstudio.backend.ai.config;

import java.time.Duration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties({
        GeminiProperties.class,
        RagProperties.class
})
public class GeminiConfig {

    @Bean("geminiRestClient")
    public RestClient geminiRestClient(
            GeminiProperties properties
    ) {

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(
                Duration.ofSeconds(
                        properties.connectTimeoutSeconds()
                )
        );

        requestFactory.setReadTimeout(
                Duration.ofSeconds(
                        properties.readTimeoutSeconds()
                )
        );

        return RestClient.builder()

                .baseUrl(properties.baseUrl())

                .requestFactory(requestFactory)

                .defaultHeader(
                        "x-goog-api-key",
                        properties.apiKey()
                )

                .defaultHeader(
                        "Content-Type",
                        MediaType.APPLICATION_JSON_VALUE
                )

                .build();
    }
}