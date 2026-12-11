package com.glowstudio.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateReminderRequest(

        @NotBlank
        @Size(max = 2000)
        String message

) {
}