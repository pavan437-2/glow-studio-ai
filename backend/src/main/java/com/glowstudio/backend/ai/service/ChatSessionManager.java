package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.dto.ChatRequest;
import com.glowstudio.backend.dto.ChatResponse;

import com.glowstudio.backend.model.ChatMessage;
import com.glowstudio.backend.model.ChatSession;
import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.PendingActionStatus;

import com.glowstudio.backend.repository.ChatSessionRepository;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;

import java.time.Duration;
import java.time.Instant;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
public class ChatSessionManager {

    private static final Duration SESSION_DURATION =
            Duration.ofHours(24);

    private static final int MAX_MESSAGES = 30;

    private final SecureRandom secureRandom =
            new SecureRandom();

    private final ChatSessionRepository chatSessionRepository;

    private final ToolCallingService toolCallingService;

    private final PendingActionManager pendingActionManager;

    public ChatSessionManager(

            ChatSessionRepository chatSessionRepository,

            ToolCallingService toolCallingService,

            PendingActionManager pendingActionManager

    ) {

        this.chatSessionRepository =
                chatSessionRepository;

        this.toolCallingService =
                toolCallingService;

        this.pendingActionManager =
                pendingActionManager;
    }

    // Process a customer message.

    public ChatResponse chat(ChatRequest request) {

        // Create a new session or retrieve an existing session.

        ChatSession session =
                request.sessionId() == null
                        ? createSession()
                        : getValidSession(request.sessionId());

        // Check whether an existing appointment action
        // needs to be resolved before continuing.

        PendingAction existingAction =
                session.getPendingAction();

        if (existingAction != null) {

            boolean activePendingAction =
                    existingAction.status()
                            == PendingActionStatus.PENDING

                    && existingAction.expiresAt()
                            .isAfter(Instant.now());

            boolean processingAction =
                    existingAction.status()
                            == PendingActionStatus.PROCESSING;

            boolean unknownAction =
                    existingAction.status()
                            == PendingActionStatus.UNKNOWN;

            if (activePendingAction
                    || processingAction
                    || unknownAction) {

                throw new ResponseStatusException(

                        HttpStatus.CONFLICT,

                        "Resolve the existing appointment action "
                                + "before continuing the conversation"
                );
            }
        }

        // Extract the current customer message.

        String message =
                request.message().trim();

        // Retrieve existing conversation history.

        List<ChatMessage> history =
                new ArrayList<>(
                        session.getMessages()
                );

        // Send conversation history, current message
        // and verified appointment context to the
        // Gemini tool-calling service.

        ToolCallingService.ToolChatResult result =
                toolCallingService.chat(

                        history,

                        message,

                        session.getVerifiedAppointment()
                );

        Instant now = Instant.now();

        // The session may have expired while Gemini
        // was processing the request.

        if (!session.getExpiresAt().isAfter(now)) {

            throw new ResponseStatusException(

                    HttpStatus.GONE,

                    "Chat session has expired. "
                            + "Please start a new conversation."
            );
        }

        // Store the customer's message.

        history.add(
                new ChatMessage(
                        "user",
                        message,
                        now
                )
        );

        // Store the AI assistant's response.

        history.add(
                new ChatMessage(
                        "model",
                        result.reply(),
                        now
                )
        );

        // Retain only the most recent conversation messages.

        session.setMessages(
                trimHistory(history)
        );

        // Save a newly prepared appointment action.
        //
        // Supports CREATE_BOOKING, CANCEL_BOOKING
        // and RESCHEDULE_BOOKING.

        if (result.pendingAction() != null) {

            session.setPendingAction(
                    result.pendingAction()
            );
        }

        // Update session activity and expiration.

        session.setUpdatedAt(now);

        session.setExpiresAt(
                now.plus(SESSION_DURATION)
        );

        // Persist conversation history and pending action.
        // Optimistic locking prevents concurrent updates
        // from silently overwriting each other.

        try {

            session = chatSessionRepository.save(session);

        } catch (OptimisticLockingFailureException exception) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Conversation changed. "
                            + "Please retry your message."
            );
        }

        // Return a safe response to the frontend.

        return new ChatResponse(

                session.getId(),

                result.reply(),

                result.executedTools(),

                session.getExpiresAt(),

                pendingActionManager.toResponse(
                        session.getPendingAction()
                )
        );
    }

    // Create a new chat session.

    private ChatSession createSession() {

        Instant now = Instant.now();

        ChatSession session =
                new ChatSession();

        session.setId(
                generateSessionId()
        );

        session.setMessages(
                new ArrayList<>()
        );

        session.setPendingAction(null);

        session.setCreatedAt(now);

        session.setUpdatedAt(now);

        session.setExpiresAt(
                now.plus(SESSION_DURATION)
        );

        return session;
    }

    // Retrieve and validate an existing chat session.

    private ChatSession getValidSession(
            String sessionId
    ) {

        ChatSession session =
                chatSessionRepository.findById(sessionId)

                        .orElseThrow(() ->
                                new ResponseStatusException(

                                        HttpStatus.NOT_FOUND,

                                        "Chat session not found or expired"
                                )
                        );

        // MongoDB TTL deletion is asynchronous.
        // Therefore, expiration must also be checked
        // explicitly inside the application.

        if (!session.getExpiresAt().isAfter(Instant.now())) {

            throw new ResponseStatusException(

                    HttpStatus.GONE,

                    "Chat session has expired. "
                            + "Please start a new conversation."
            );
        }

        return session;
    }

    // Limit stored conversation history.

    private List<ChatMessage> trimHistory(
            List<ChatMessage> history
    ) {

        if (history.size() <= MAX_MESSAGES) {

            return new ArrayList<>(history);
        }

        int startIndex =
                history.size() - MAX_MESSAGES;

        return new ArrayList<>(
                history.subList(
                        startIndex,
                        history.size()
                )
        );
    }

    // Generate a secure, unpredictable session ID.

    private String generateSessionId() {

        byte[] bytes = new byte[32];

        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }
}