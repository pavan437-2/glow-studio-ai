package com.glowstudio.backend.dto;

public record ReminderStatsResponse(

        long upcomingAppointments,

        long totalDrafts,

        long totalSent,

        long totalDiscarded

) {
}