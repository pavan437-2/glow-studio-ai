package com.glowstudio.backend.controller;

import com.glowstudio.backend.ai.service.ChatSessionManager;
import com.glowstudio.backend.dto.ChatRequest;
import com.glowstudio.backend.dto.ChatResponse;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatSessionManager chatSessionManager;

    public ChatController(
            ChatSessionManager chatSessionManager
    ) {

        this.chatSessionManager = chatSessionManager;
    }

    @PostMapping("/message")
    public ChatResponse sendMessage(
            @Valid @RequestBody ChatRequest request
    ) {

        return chatSessionManager.chat(request);
    }
}