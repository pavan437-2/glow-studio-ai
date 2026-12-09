package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.dto.ChatRequest;
import com.glowstudio.backend.dto.ChatResponse;
import com.glowstudio.backend.model.ChatMessage;
import com.glowstudio.backend.model.ChatSession;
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

    public ChatSessionManager(
            ChatSessionRepository chatSessionRepository,
            ToolCallingService toolCallingService
    ) {

        this.chatSessionRepository = chatSessionRepository;

        this.toolCallingService = toolCallingService;
    }

    public ChatResponse chat(ChatRequest request) {

        ChatSession session;

        if (request.sessionId() == null) {

            session = createSession();

        } else {

            session = getValidSession(
                    request.sessionId()
            );
        }

        String message = request.message().trim();

        List<ChatMessage> history =
                new ArrayList<>(session.getMessages());

        ToolCallingService.ToolChatResult result =
                toolCallingService.chat(
                        history,
                        message
                );

        Instant now = Instant.now();

        if (!session.getExpiresAt().isAfter(now)) {

            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "Chat session has expired"
            );
        }

        history.add(
                new ChatMessage(
                        "user",
                        message,
                        now
                )
        );

        history.add(
                new ChatMessage(
                        "model",
                        result.reply(),
                        now
                )
        );

        session.setMessages(
                trimHistory(history)
        );

        session.setUpdatedAt(now);

        session.setExpiresAt(
                now.plus(SESSION_DURATION)
        );

        try {

            session = chatSessionRepository.save(session);

        } catch (OptimisticLockingFailureException exception) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Conversation changed. Please retry your message."
            );
        }

        return new ChatResponse(
                session.getId(),
                result.reply(),
                result.executedTools(),
                session.getExpiresAt()
        );
    }

    private ChatSession createSession() {

        Instant now = Instant.now();

        ChatSession session = new ChatSession();

        session.setId(generateSessionId());

        session.setMessages(new ArrayList<>());

        session.setCreatedAt(now);

        session.setUpdatedAt(now);

        session.setExpiresAt(
                now.plus(SESSION_DURATION)
        );

        return session;
    }

    private ChatSession getValidSession(String sessionId) {

        ChatSession session = chatSessionRepository
                .findById(sessionId)
                .orElseThrow(
                        () -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Chat session not found or expired"
                        )
                );

        if (!session.getExpiresAt().isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "Chat session has expired"
            );
        }

        return session;
    }

    private List<ChatMessage> trimHistory(
            List<ChatMessage> messages
    ) {

        if (messages.size() <= MAX_MESSAGES) {

            return new ArrayList<>(messages);
        }

        return new ArrayList<>(
                messages.subList(
                        messages.size() - MAX_MESSAGES,
                        messages.size()
                )
        );
    }

    private String generateSessionId() {

        byte[] randomBytes = new byte[32];

        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }
}