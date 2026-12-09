package com.glowstudio.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ConfirmActionRequest(

        @NotBlank(
                message = "Session ID is required"
        )
        @Pattern(
                regexp = "^[A-Za-z0-9_-]{43}$",
                message = "Invalid session ID"
        )
        String sessionId,

        @NotBlank(
                message = "Action ID is required"
        )
        @Pattern(
                regexp = "^[A-Za-z0-9_-]{43}$",
                message = "Invalid action ID"
        )
        String actionId

) {
}