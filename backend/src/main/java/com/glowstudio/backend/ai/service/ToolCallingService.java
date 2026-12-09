package com.glowstudio.backend.ai.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.glowstudio.backend.ai.client.GeminiClient;

import com.glowstudio.backend.ai.client.GeminiResponseParser;

import com.glowstudio.backend.ai.prompt.SalonSystemPrompt;

import com.glowstudio.backend.ai.tool.BookingToolDefinitions;

import com.glowstudio.backend.ai.tool.BookingToolExecutor;

@Service
public class ToolCallingService {

    private static final int MAX_TOOL_ROUNDS = 6;

    private static final int MAX_TOTAL_TOOL_CALLS = 12;

    private final GeminiClient geminiClient;

    private final BookingToolExecutor toolExecutor;

    public ToolCallingService(

            GeminiClient geminiClient,

            BookingToolExecutor toolExecutor

    ) {

        this.geminiClient = geminiClient;

        this.toolExecutor = toolExecutor;
    }

    public record ToolChatResult(

            String reply,

            List<String> executedTools

    ) {
    }

    public ToolChatResult chat(String message) {

        List<Map<String, Object>> contents =
                new ArrayList<>();

        List<String> executedTools =
                new ArrayList<>();

        contents.add(

                Map.of(

                        "role", "user",

                        "parts",
                        List.of(
                                Map.of("text", message)
                        )
                )
        );

        int totalToolCalls = 0;

        for (int round = 0;
             round <= MAX_TOOL_ROUNDS;
             round++) {

            Map<String, Object> request =
                    new LinkedHashMap<>();

            request.put(

                    "systemInstruction",

                    Map.of(

                            "parts",

                            List.of(
                                    Map.of(
                                            "text",
                                            SalonSystemPrompt.build()
                                    )
                            )
                    )
            );

            request.put(
                    "contents",
                    contents
            );

            request.put(
                    "tools",
                    BookingToolDefinitions.getTools()
            );

            request.put(

                    "toolConfig",

                    Map.of(

                            "functionCallingConfig",

                            Map.of("mode", "AUTO")
                    )
            );

            request.put(

                    "generationConfig",

                    Map.of(

                            "temperature", 0.2,

                            "maxOutputTokens", 2048
                    )
            );

            // Send conversation to Gemini

            Map<String, Object> response =
                    geminiClient.generateContent(request);

            // Preserve complete model content

            Map<String, Object> modelContent =
                    GeminiResponseParser.getModelContent(
                            response
                    );

            var functionCalls =
                    GeminiResponseParser.getFunctionCalls(
                            modelContent
                    );

            // If Gemini returns text, finish the loop

            if (functionCalls.isEmpty()) {

                String reply =
                        GeminiResponseParser.getText(
                                modelContent
                        );

                if (reply.isBlank()) {

                    reply =
                            "I couldn't complete your request. "
                            + "Please try again.";
                }

                return new ToolChatResult(

                        reply,

                        List.copyOf(executedTools)
                );
            }

            // Prevent excessive tool calls

            if (round == MAX_TOOL_ROUNDS
                    || totalToolCalls + functionCalls.size()
                    > MAX_TOTAL_TOOL_CALLS) {

                break;
            }

            // Add original model response to history

            contents.add(modelContent);

            List<Map<String, Object>> functionResponses =
                    new ArrayList<>();

            // Execute every requested function

            for (var call : functionCalls) {

                Map<String, Object> toolResult =
                        toolExecutor.execute(

                                call.name(),

                                call.arguments()
                        );

                executedTools.add(call.name());

                totalToolCalls++;

                Map<String, Object> functionResponse =
                        new LinkedHashMap<>();

                functionResponse.put(
                        "name",
                        call.name()
                );

                functionResponse.put(
                        "response",
                        toolResult
                );

                if (call.id() != null) {

                    functionResponse.put(
                            "id",
                            call.id()
                    );
                }

                functionResponses.add(

                        Map.of(

                                "functionResponse",

                                functionResponse
                        )
                );
            }

            // Return tool results to Gemini

            contents.add(

                    Map.of(

                            "role", "user",

                            "parts", functionResponses
                    )
            );
        }

        return new ToolChatResult(

                "I couldn't complete your request within "
                + "the available processing limit. "
                + "Please try a more specific request.",

                List.copyOf(executedTools)
        );
    }
}