package com.glowstudio.backend.controller;

import com.glowstudio.backend.ai.service.ChatSessionManager;
import com.glowstudio.backend.ai.service.ChatActionManager;

import com.glowstudio.backend.dto.ChatRequest;
import com.glowstudio.backend.dto.ChatResponse;
import com.glowstudio.backend.dto.ConfirmActionRequest;
import com.glowstudio.backend.dto.ConfirmActionResponse;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatSessionManager chatSessionManager;

    private final ChatActionManager chatActionManager;

    public ChatController(

            ChatSessionManager chatSessionManager,

            ChatActionManager chatActionManager

    ) {

        this.chatSessionManager =
                chatSessionManager;

        this.chatActionManager =
                chatActionManager;
    }

    // Existing conversation endpoint.

    @PostMapping("/message")
    public ChatResponse sendMessage(

            @Valid
            @RequestBody
            ChatRequest request

    ) {

        return chatSessionManager.chat(
                request
        );
    }

    // Explicit appointment confirmation.

    @PostMapping("/confirm")
    public ConfirmActionResponse confirmAction(

            @Valid
            @RequestBody
            ConfirmActionRequest request

    ) {

        return chatActionManager.confirm(
                request
        );
    }

    // Reject a prepared appointment.

    @PostMapping("/reject")
    public ConfirmActionResponse rejectAction(

            @Valid
            @RequestBody
            ConfirmActionRequest request

    ) {

        return chatActionManager.reject(
                request
        );
    }

    // Retrieve current action status.

    @PostMapping("/action-status")
    public ConfirmActionResponse getActionStatus(

            @Valid
            @RequestBody
            ConfirmActionRequest request

    ) {

        return chatActionManager.getStatus(
                request
        );
    }
}