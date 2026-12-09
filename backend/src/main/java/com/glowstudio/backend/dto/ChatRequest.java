package com.glowstudio.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChatRequest(

        @Pattern(
                regexp = "^[A-Za-z0-9_-]{43}$",
                message = "Invalid session ID"
        )
        String sessionId,

        @NotBlank(message = "Message is required")
        @Size(
                max = 1000,
                message = "Message cannot exceed 1000 characters"
        )
        String message

) {
}
