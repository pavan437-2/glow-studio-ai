package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.HandoverReason;

public record HandoverSuggestionResponse(

        HandoverReason reason,

        String summary

) {
}