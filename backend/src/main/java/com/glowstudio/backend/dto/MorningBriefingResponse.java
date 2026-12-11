package com.glowstudio.backend.dto;

import java.time.Instant;

public record MorningBriefingResponse(

        MorningBriefingStats stats,

        String summary,

        boolean aiGenerated,

        String message,

        Instant generatedAt

) {
}