package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.HandoverStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateHandoverStatusRequest(

        @NotNull(message = "Status is required")
        HandoverStatus status,

        @Size(max = 100)
        String assignedTo,

        @Size(max = 2000)
        String staffNotes

) {
}