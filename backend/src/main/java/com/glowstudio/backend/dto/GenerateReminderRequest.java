package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.ReminderLanguage;
import com.glowstudio.backend.model.ReminderChannel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GenerateReminderRequest(

        @NotBlank
        @Size(max = 100)
        String appointmentId,

        @NotNull
        ReminderLanguage language,

        @NotNull
        ReminderChannel channel

) {
}