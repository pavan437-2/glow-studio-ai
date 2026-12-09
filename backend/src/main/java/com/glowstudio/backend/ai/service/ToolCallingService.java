package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.ai.client.GeminiClient;
import com.glowstudio.backend.ai.client.GeminiResponseParser;
import com.glowstudio.backend.ai.prompt.SalonSystemPrompt;
import com.glowstudio.backend.ai.tool.BookingToolDefinitions;
import com.glowstudio.backend.ai.tool.BookingToolExecutor;
import com.glowstudio.backend.model.ChatMessage;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ToolCallingService {

    private static final int MAX_TOOL_ROUNDS = 6;

    private static final int MAX_TOTAL_TOOL_CALLS = 12;

    private final GeminiClient geminiClient;

    private final BookingToolExecutor bookingToolExecutor;

    public ToolCallingService(
            GeminiClient geminiClient,
            BookingToolExecutor bookingToolExecutor
    ) {

        this.geminiClient = geminiClient;

        this.bookingToolExecutor = bookingToolExecutor;
    }

    public record ToolChatResult(
            String reply,
            List<String> executedTools
    ) {
    }

    // Existing single-message chat method.
    // Maintains compatibility with the test-tools endpoint.

    public ToolChatResult chat(String message) {

        return chat(List.of(), message);
    }

    // New multi-turn chat method with conversation history.

    public ToolChatResult chat(
            List<ChatMessage> history,
            String message
    ) {

        List<Map<String, Object>> contents =
                new ArrayList<>();

        // Add previous conversation messages.

        for (ChatMessage previousMessage : history) {

            if (!"user".equals(previousMessage.role())
                    && !"model".equals(previousMessage.role())) {

                continue;
            }

            contents.add(
                    Map.of(
                            "role", previousMessage.role(),
                            "parts", List.of(
                                    Map.of(
                                            "text",
                                            previousMessage.content()
                                    )
                            )
                    )
            );
        }

        // Add the current customer message.

        contents.add(
                Map.of(
                        "role", "user",
                        "parts", List.of(
                                Map.of("text", message)
                        )
                )
        );

        List<String> executedTools = new ArrayList<>();

        // Execute Gemini function-calling rounds.

        for (int round = 0;
             round <= MAX_TOOL_ROUNDS;
             round++) {

            Map<String, Object> request =
                    new LinkedHashMap<>();

            // System instructions.

            request.put(
                    "systemInstruction",
                    Map.of(
                            "parts", List.of(
                                    Map.of(
                                            "text",
                                            SalonSystemPrompt.build()
                                    )
                            )
                    )
            );

            // Previous messages, current message,
            // and tool responses.

            request.put("contents", contents);

            // Available booking tools.

            request.put(
                    "tools",
                    BookingToolDefinitions.getTools()
            );

            // Allow Gemini to decide when to call tools.

            request.put(
                    "toolConfig",
                    Map.of(
                            "functionCallingConfig",
                            Map.of("mode", "AUTO")
                    )
            );

            // Model generation configuration.

            request.put(
                    "generationConfig",
                    Map.of(
                            "temperature", 0.2,
                            "maxOutputTokens", 2048
                    )
            );

            // Send request to Gemini.

            Map<String, Object> response =
                    geminiClient.generateContent(request);

            // Extract the original model content.

            Map<String, Object> modelContent =
                    GeminiResponseParser.getModelContent(
                            response
                    );

            // Extract requested function calls.

            List<GeminiResponseParser.FunctionCall>
                    functionCalls =
                    GeminiResponseParser.getFunctionCalls(
                            modelContent
                    );

            // If Gemini does not request any tools,
            // return the final text response.

            if (functionCalls.isEmpty()) {

                String reply =
                        GeminiResponseParser.getText(
                                modelContent
                        );

                if (reply == null || reply.isBlank()) {

                    reply = "I'm sorry, I couldn't generate "
                            + "a response. Please try again.";
                }

                return new ToolChatResult(
                        reply,
                        List.copyOf(executedTools)
                );
            }

            // Prevent unlimited tool-calling rounds.

            if (round >= MAX_TOOL_ROUNDS) {

                break;
            }

            // Prevent excessive tool executions.

            if (executedTools.size()
                    + functionCalls.size()
                    > MAX_TOTAL_TOOL_CALLS) {

                break;
            }

            // Preserve the original Gemini model content.
            // This is important for function calls,
            // thought signatures and model metadata.

            contents.add(modelContent);

            List<Map<String, Object>> functionResponseParts =
                    new ArrayList<>();

            // Execute every requested function.

            for (GeminiResponseParser.FunctionCall functionCall
                    : functionCalls) {

                String toolName = functionCall.name();

                Map<String, Object> arguments =
                        functionCall.arguments();

                // Execute the actual backend tool.

                Map<String, Object> toolResult =
                        bookingToolExecutor.execute(
                                toolName,
                                arguments
                        );

                executedTools.add(toolName);

                // Prepare the Gemini function response.

                Map<String, Object> functionResponse =
                        new LinkedHashMap<>();

                functionResponse.put(
                        "name",
                        toolName
                );

                functionResponse.put(
                        "response",
                        toolResult
                );

                // Preserve the function call ID when available.

                if (functionCall.id() != null
                        && !functionCall.id().isBlank()) {

                    functionResponse.put(
                            "id",
                            functionCall.id()
                    );
                }

                functionResponseParts.add(
                        Map.of(
                                "functionResponse",
                                functionResponse
                        )
                );
            }

            // Send tool execution results back to Gemini
            // during the next iteration.

            contents.add(
                    Map.of(
                            "role", "user",
                            "parts", functionResponseParts
                    )
            );
        }

        // Safe fallback when the processing limit is reached.

        return new ToolChatResult(
                "I'm sorry, your request requires more "
                        + "processing than expected. "
                        + "Please try asking in a simpler way.",
                List.copyOf(executedTools)
        );
    }
}