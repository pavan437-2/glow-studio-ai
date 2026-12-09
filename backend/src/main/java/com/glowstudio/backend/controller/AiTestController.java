package com.glowstudio.backend.controller;

import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.context.annotation.Profile;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.glowstudio.backend.ai.client.GeminiClient;
import com.glowstudio.backend.ai.prompt.SalonSystemPrompt;

@Profile("dev")
@RestController
@RequestMapping("/api/ai")
public class AiTestController {

    private final GeminiClient geminiClient;

    public AiTestController(
            GeminiClient geminiClient
    ) {

        this.geminiClient = geminiClient;
    }

    public record TestRequest(

            @NotBlank
            @Size(max = 1000)
            String message

    ) {
    }

    @PostMapping("/test")
    public Map<String, Object> testAi(

            @Valid
            @RequestBody
            TestRequest request

    ) {

        return geminiClient.generateText(

                SalonSystemPrompt.build(),

                request.message()
        );
    }
}