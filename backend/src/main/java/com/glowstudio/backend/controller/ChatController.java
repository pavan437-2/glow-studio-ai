package com.glowstudio.backend.controller;

import com.glowstudio.backend.ai.service.ChatSessionManager;
import com.glowstudio.backend.ai.service.ChatActionManager;

import com.glowstudio.backend.dto.ChatRequest;
import com.glowstudio.backend.dto.ChatResponse;
import com.glowstudio.backend.dto.ConfirmActionRequest;
import com.glowstudio.backend.dto.ConfirmActionResponse;
import com.glowstudio.backend.dto.BookingCredentialResponse;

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

    // 1. Send a message to the AI booking assistant.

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

    // 2. Confirm a prepared appointment.

    @PostMapping("/confirm")
    public ConfirmActionResponse confirm(

            @Valid
            @RequestBody
            ConfirmActionRequest request

    ) {

        return chatActionManager.confirm(
                request
        );
    }

    // 3. Reject a prepared appointment.

    @PostMapping("/reject")
    public ConfirmActionResponse reject(

            @Valid
            @RequestBody
            ConfirmActionRequest request

    ) {

        return chatActionManager.reject(
                request
        );
    }

    // 4. Retrieve and reconcile appointment action status.

    @PostMapping("/action-status")
    public ConfirmActionResponse getStatus(

            @Valid
            @RequestBody
            ConfirmActionRequest request

    ) {

        return chatActionManager.getStatus(
                request
        );
    }

    // 5. Explicitly recover booking management credentials.
    //
    // This operation generates a new management token
    // and invalidates the previous token.

    @PostMapping("/recover-credentials")
    public BookingCredentialResponse recoverCredentials(

            @Valid
            @RequestBody
            ConfirmActionRequest request

    ) {

        return chatActionManager.recoverCredentials(
                request
        );
    }
}