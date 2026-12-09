package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.ai.client.GeminiClient;
import com.glowstudio.backend.ai.client.GeminiResponseParser;
import com.glowstudio.backend.ai.prompt.SalonSystemPrompt;
import com.glowstudio.backend.ai.tool.BookingToolDefinitions;
import com.glowstudio.backend.ai.tool.BookingToolExecutor;
import com.glowstudio.backend.ai.tool.ToolExecutionContext;

import com.glowstudio.backend.model.ChatMessage;
import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.VerifiedAppointment;

import org.springframework.stereotype.Service;

import java.time.Instant;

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

    // Result returned after completing the tool-calling loop.

    public record ToolChatResult(

            String reply,

            List<String> executedTools,

            PendingAction pendingAction

    ) {

        // Maintains compatibility with existing responses
        // that do not contain a pending action.

        public ToolChatResult(
                String reply,
                List<String> executedTools
        ) {

            this(
                    reply,
                    executedTools,
                    null
            );
        }
    }

    // Existing single-message method.
    // Used by /api/ai/test-tools.
    // Only read-only tools are allowed.

    public ToolChatResult chat(String message) {

        return chat(

                List.of(),

                message,

                false,

                null
        );
    }

    // Persistent conversation method.
    // Booking preparation is allowed.
    // No verified appointment context is provided.

    public ToolChatResult chat(

            List<ChatMessage> history,

            String message

    ) {

        return chat(

                history,

                message,

                true,

                null
        );
    }

    // Persistent conversation with verified appointment access.
    // Supports booking, cancellation and rescheduling preparation.

    public ToolChatResult chat(

            List<ChatMessage> history,

            String message,

            VerifiedAppointment verifiedAppointment

    ) {

        return chat(

                history,

                message,

                true,

                verifiedAppointment
        );
    }

    // Main tool-calling implementation.

    private ToolChatResult chat(

            List<ChatMessage> history,

            String message,

            boolean allowPendingActions,

            VerifiedAppointment verifiedAppointment

    ) {

        // Check whether the verified appointment context
        // is present and has not expired.

        boolean appointmentVerified =

                verifiedAppointment != null

                && verifiedAppointment.expiresAt()
                        .isAfter(Instant.now());

        // Create a separate execution context for each request.
        // Expired verification is not passed into the tools.

        ToolExecutionContext context =

                allowPendingActions

                        ? new ToolExecutionContext(

                                appointmentVerified

                                        ? verifiedAppointment

                                        : null
                        )

                        : null;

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
                                Map.of(
                                        "text",
                                        message
                                )
                        )
                )
        );

        // Track executed tools.

        List<String> executedTools =
                new ArrayList<>();

        // Execute Gemini function-calling rounds.

        for (int round = 0;
             round <= MAX_TOOL_ROUNDS;
             round++) {

            Map<String, Object> request =
                    new LinkedHashMap<>();

            // Add system instructions.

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

            // Add conversation history and current message.

            request.put(
                    "contents",
                    contents
            );

            // Select tools based on the execution mode
            // and verified appointment access.

            request.put(

                    "tools",

                    allowPendingActions

                            ? BookingToolDefinitions.getSessionTools(
                                    appointmentVerified
                            )

                            : BookingToolDefinitions.getTools()
            );

            // Allow Gemini to automatically select tools.

            request.put(
                    "toolConfig",
                    Map.of(
                            "functionCallingConfig",
                            Map.of(
                                    "mode",
                                    "AUTO"
                            )
                    )
            );

            // Configure model generation.

            request.put(
                    "generationConfig",
                    Map.of(
                            "temperature", 0.2,
                            "maxOutputTokens", 2048
                    )
            );

            // Send the request to Gemini.

            Map<String, Object> response =
                    geminiClient.generateContent(
                            request
                    );

            // Extract the original Gemini model content.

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

            // If no tools are requested,
            // return Gemini's final text response.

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

            // Preserve original Gemini model content,
            // including function calls and thought signatures.

            contents.add(modelContent);

            List<Map<String, Object>> functionResponseParts =
                    new ArrayList<>();

            // Execute requested tools.

            for (GeminiResponseParser.FunctionCall functionCall
                    : functionCalls) {

                String toolName =
                        functionCall.name();

                Map<String, Object> arguments =
                        functionCall.arguments();

                // Execute the tool with the request-specific context.

                Map<String, Object> toolResult =
                        bookingToolExecutor.execute(
                                toolName,
                                arguments,
                                context
                        );

                executedTools.add(toolName);

                // If an appointment action has been prepared,
                // stop the Gemini tool-calling loop immediately.
                //
                // Return a deterministic response based on
                // the prepared action type.

                if (context != null

                        && context.hasPendingAction()) {

                    PendingAction action =
                            context.getPendingAction();

                    String reply = switch (action.type()) {

                        case CREATE_BOOKING ->

                                "Your appointment details are ready. "
                                        + "Please review and confirm your booking.";

                        case CANCEL_BOOKING ->

                                "Your cancellation request is ready. "
                                        + "Please review and confirm the cancellation.";

                        case RESCHEDULE_BOOKING ->

                                "Your new appointment time is ready. "
                                        + "Please review and confirm the rescheduling.";
                    };

                    return new ToolChatResult(

                            reply,

                            List.copyOf(executedTools),

                            action
                    );
                }

                // Prepare the normal function response.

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

            // Add tool responses to the conversation.
            // Gemini receives them in the next iteration.

            contents.add(
                    Map.of(
                            "role", "user",

                            "parts",
                            functionResponseParts
                    )
            );
        }

        // Safe fallback when processing limits are reached.

        return new ToolChatResult(

                "I'm sorry, your request requires more "
                        + "processing than expected. "
                        + "Please try asking in a simpler way.",

                List.copyOf(executedTools)
        );
    }
}