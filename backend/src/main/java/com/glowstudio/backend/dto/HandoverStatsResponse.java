package com.glowstudio.backend.dto;

public record HandoverStatsResponse(

        long total,

        long open,

        long inProgress,

        long resolved

) {
}