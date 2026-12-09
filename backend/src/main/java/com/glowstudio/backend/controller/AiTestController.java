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

import com.glowstudio.backend.ai.service.ToolCallingService;

@Profile("dev")
@RestController
@RequestMapping("/api/ai")
public class AiTestController {

    private final GeminiClient geminiClient;

    private final ToolCallingService toolCallingService;

    public AiTestController(

            GeminiClient geminiClient,

            ToolCallingService toolCallingService

    ) {

        this.geminiClient = geminiClient;

        this.toolCallingService = toolCallingService;
    }

    public record TestRequest(

            @NotBlank

            @Size(max = 1000)

            String message

    ) {
    }

    // Basic Gemini test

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

    // Gemini tool calling test

    @PostMapping("/test-tools")
    public ToolCallingService.ToolChatResult testTools(

            @Valid

            @RequestBody

            TestRequest request

    ) {

        return toolCallingService.chat(
                request.message()
        );
    }
}