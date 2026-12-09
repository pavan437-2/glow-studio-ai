package com.glowstudio.backend.controller;

import com.glowstudio.backend.ai.service.ChatSessionManager;
import com.glowstudio.backend.ai.service.ChatActionManager;
import com.glowstudio.backend.ai.service.ChatAppointmentAccessService;

import com.glowstudio.backend.dto.ChatRequest;
import com.glowstudio.backend.dto.ChatResponse;
import com.glowstudio.backend.dto.ConfirmActionRequest;
import com.glowstudio.backend.dto.ConfirmActionResponse;
import com.glowstudio.backend.dto.BookingCredentialResponse;
import com.glowstudio.backend.dto.VerifyChatAppointmentRequest;
import com.glowstudio.backend.dto.VerifiedAppointmentResponse;

import jakarta.validation.Valid;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatSessionManager
            chatSessionManager;

    private final ChatActionManager
            chatActionManager;

    private final ChatAppointmentAccessService
            chatAppointmentAccessService;

    public ChatController(

            ChatSessionManager chatSessionManager,

            ChatActionManager chatActionManager,

            ChatAppointmentAccessService chatAppointmentAccessService

    ) {

        this.chatSessionManager =
                chatSessionManager;

        this.chatActionManager =
                chatActionManager;

        this.chatAppointmentAccessService =
                chatAppointmentAccessService;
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

    // 6. Verify an existing appointment for chat access.

    @PostMapping("/verify-appointment")
    public VerifiedAppointmentResponse verifyAppointment(

            @Valid
            @RequestBody
            VerifyChatAppointmentRequest request

    ) {

        try {

            return chatAppointmentAccessService
                    .verifyAppointment(request);

        } catch (OptimisticLockingFailureException exception) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Chat session changed. "
                            + "Please retry verification."
            );
        }
    }
}