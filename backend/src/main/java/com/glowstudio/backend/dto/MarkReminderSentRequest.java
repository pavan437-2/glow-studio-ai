package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.ReminderChannel;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.AssertTrue;

public record MarkReminderSentRequest(

        @NotNull
        ReminderChannel channel,

        @AssertTrue(
            message = "You must confirm that the reminder was sent manually"
        )
        boolean sentManually

) {
}