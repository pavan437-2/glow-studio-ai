package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.ai.client.GeminiClient;
import com.glowstudio.backend.ai.client.GeminiResponseParser;
import com.glowstudio.backend.ai.prompt.SalonSystemPrompt;

import com.glowstudio.backend.ai.rag.tool.GroundedChatAnswer;
import com.glowstudio.backend.ai.rag.tool.GroundedChatAnswerService;
import com.glowstudio.backend.ai.rag.tool.KnowledgeEvidenceRegistry;

import com.glowstudio.backend.ai.tool.BookingToolDefinitions;
import com.glowstudio.backend.ai.tool.BookingToolExecutor;
import com.glowstudio.backend.ai.tool.ToolExecutionContext;

import com.glowstudio.backend.dto.KnowledgeCitation;
import com.glowstudio.backend.dto.HandoverSuggestionResponse;

import com.glowstudio.backend.model.ChatMessage;
import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.VerifiedAppointment;

import org.springframework.stereotype.Service;

import tools.jackson.databind.ObjectMapper;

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

    private final GroundedChatAnswerService
            groundedChatAnswerService;

    private final ObjectMapper objectMapper;

    public ToolCallingService(

            GeminiClient geminiClient,

            BookingToolExecutor bookingToolExecutor,

            GroundedChatAnswerService groundedChatAnswerService,

            ObjectMapper objectMapper

    ) {

        this.geminiClient = geminiClient;

        this.bookingToolExecutor = bookingToolExecutor;

        this.groundedChatAnswerService =
                groundedChatAnswerService;

        this.objectMapper = objectMapper;
    }

    // Final result returned by the tool-calling loop.

    public record ToolChatResult(

            String reply,

            List<String> executedTools,

            PendingAction pendingAction,

            List<KnowledgeCitation> citations,

            HandoverSuggestionResponse handoverSuggestion

    ) {

        public ToolChatResult {

            executedTools = executedTools == null

                    ? List.of()

                    : List.copyOf(executedTools);

            citations = citations == null

                    ? List.of()

                    : List.copyOf(citations);
        }

        // Compatibility with read-only responses.

        public ToolChatResult(

                String reply,

                List<String> executedTools

        ) {

            this(

                    reply,

                    executedTools,

                    null,

                    List.of(),

                    null
            );
        }

        // Compatibility with appointment actions.

        public ToolChatResult(

                String reply,

                List<String> executedTools,

                PendingAction pendingAction

        ) {

            this(

                    reply,

                    executedTools,

                    pendingAction,

                    List.of(),

                    null
            );
        }

        // Compatibility with RAG responses.

        public ToolChatResult(

                String reply,

                List<String> executedTools,

                PendingAction pendingAction,

                List<KnowledgeCitation> citations

        ) {

            this(

                    reply,

                    executedTools,

                    pendingAction,

                    citations,

                    null
            );
        }
    }

    // Development endpoint.
    // Only read-only tools are allowed.

    public ToolChatResult chat(String message) {

        return chat(

                List.of(),

                message,

                false,

                null
        );
    }

    // Persistent conversation without verified appointment.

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

    // Persistent conversation with verified appointment.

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

    // Main Gemini function-calling implementation.

    private ToolChatResult chat(

            List<ChatMessage> history,

            String message,

            boolean allowPendingActions,

            VerifiedAppointment verifiedAppointment

    ) {

        boolean appointmentVerified =

                verifiedAppointment != null

                && verifiedAppointment.expiresAt()
                        .isAfter(Instant.now());

        // Create a separate tool execution context
        // for the current customer request.

        ToolExecutionContext context =

                allowPendingActions

                        ? new ToolExecutionContext(

                                appointmentVerified

                                        ? verifiedAppointment

                                        : null
                        )

                        : null;

        // Create a separate evidence registry
        // for every customer message.

        KnowledgeEvidenceRegistry evidenceRegistry =
                new KnowledgeEvidenceRegistry();

        List<Map<String, Object>> contents =
                new ArrayList<>();

        // Add previous conversation messages.

        for (ChatMessage previousMessage : history) {

            if (!"user".equals(previousMessage.role())

                    && !"model".equals(previousMessage.role())) {

                continue;
            }

            String previousContent =
                    previousMessage.content();

            // Previous source identifiers belong to older turns.
            // Remove them from model history to avoid citation reuse.
            // Stored MongoDB messages remain unchanged.

            if ("model".equals(previousMessage.role())) {

                previousContent =
                        previousContent.replaceAll(
                                "\\[S\\d+\\]",
                                ""
                        ).trim();
            }

            if (previousContent.isBlank()) {

                continue;
            }

            contents.add(

                    Map.of(

                            "role",
                            previousMessage.role(),

                            "parts",
                            List.of(

                                    Map.of(

                                            "text",

                                            previousContent
                                    )
                            )
                    )
            );
        }

        // Add current customer message.

        contents.add(

                Map.of(

                        "role",
                        "user",

                        "parts",
                        List.of(

                                Map.of(

                                        "text",

                                        message
                                )
                        )
                )
        );

        List<String> executedTools =
                new ArrayList<>();

        // Execute Gemini function-calling rounds.

        for (int round = 0;

             round <= MAX_TOOL_ROUNDS;

             round++) {

            Map<String, Object> request =
                    new LinkedHashMap<>();

            // Add existing salon, RAG and handover instructions.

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

            // Select available tools based on permissions.

            request.put(

                    "tools",

                    allowPendingActions

                            ? BookingToolDefinitions.getSessionTools(
                                    appointmentVerified
                            )

                            : BookingToolDefinitions.getTools()
            );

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

            request.put(

                    "generationConfig",

                    Map.of(

                            "temperature",
                            0.2,

                            "maxOutputTokens",
                            2048
                    )
            );

            // Send request to Gemini.

            Map<String, Object> response =
                    geminiClient.generateContent(
                            request
                    );

            // Preserve original Gemini model content.

            Map<String, Object> modelContent =
                    GeminiResponseParser.getModelContent(
                            response
                    );

            List<GeminiResponseParser.FunctionCall>
                    functionCalls =

                    GeminiResponseParser.getFunctionCalls(
                            modelContent
                    );

            // No function calls means Gemini has
            // generated its final text response.

            if (functionCalls.isEmpty()) {

                String reply =
                        GeminiResponseParser.getText(
                                modelContent
                        );

                // Validate citations against evidence
                // retrieved during this customer message.

                GroundedChatAnswer groundedAnswer =
                        groundedChatAnswerService.validate(

                                reply,

                                evidenceRegistry
                        );

                return new ToolChatResult(

                        groundedAnswer.reply(),

                        List.copyOf(executedTools),

                        null,

                        groundedAnswer.citations()
                );
            }

            // Prevent unlimited function-calling rounds.

            if (round >= MAX_TOOL_ROUNDS) {

                break;
            }

            // Prevent excessive tool executions.

            if (executedTools.size()

                    + functionCalls.size()

                    > MAX_TOTAL_TOOL_CALLS) {

                break;
            }

            // STEP 903:
            // Prevent conflicting preparation requests.

            long preparationCount = functionCalls.stream()

                    .filter(call ->

                            "prepare_handover".equals(call.name())

                            || "prepare_booking".equals(call.name())

                            || "prepare_cancellation".equals(call.name())

                            || "prepare_reschedule".equals(call.name())
                    )

                    .count();

            if (preparationCount > 1) {

                return new ToolChatResult(

                        "I can help with one request at a time. "
                                + "Would you like to continue with your "
                                + "appointment or speak with our salon team?",

                        List.copyOf(executedTools),

                        null,

                        List.of(),

                        null
                );
            }

            // Preserve original model content, including
            // function calls and Gemini thought signatures.

            contents.add(modelContent);

            List<Map<String, Object>> functionResponseParts =
                    new ArrayList<>();

            // Execute requested functions.

            for (GeminiResponseParser.FunctionCall functionCall
                    : functionCalls) {

                String toolName =
                        functionCall.name();

                Map<String, Object> arguments =
                        functionCall.arguments();

                Map<String, Object> toolResult =
                        bookingToolExecutor.execute(

                                toolName,

                                arguments,

                                context
                        );

                executedTools.add(toolName);

                // STEP 904:
                // Handle human handover suggestions.

                if ("prepare_handover".equals(toolName)

                        && context != null

                        && Boolean.TRUE.equals(
                                toolResult.get("success")
                        )

                        && "HANDOVER_SUGGESTED".equals(
                                toolResult.get("status")
                        )

                        && toolResult.get("handoverSuggestion")
                                instanceof HandoverSuggestionResponse suggestion) {

                    return new ToolChatResult(

                            "Of course! Please complete the form below "
                                    + "to request assistance from our salon team.",

                            List.copyOf(executedTools),

                            null,

                            List.of(),

                            suggestion
                    );
                }

                // Register retrieved knowledge evidence.
                // Other tool responses remain unchanged.

                toolResult =
                        evidenceRegistry.registerToolResponse(

                                toolName,

                                toolResult,

                                objectMapper
                        );

                // Preserve the existing deterministic
                // appointment confirmation behavior.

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

                    // No citations are required for
                    // deterministic confirmation messages.

                    return new ToolChatResult(

                            reply,

                            List.copyOf(executedTools),

                            action,

                            List.of()
                    );
                }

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

                // Preserve Gemini function call ID.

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

            // Add tool responses to conversation context.

            contents.add(

                    Map.of(

                            "role",
                            "user",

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

                List.copyOf(executedTools),

                null,

                List.of()
        );
    }
}