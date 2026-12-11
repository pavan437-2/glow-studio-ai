package com.glowstudio.backend.dto;

public record StylistBriefingResponse(

        String stylistId,

        String stylistName,

        boolean workingToday,

        String availabilityStatus,

        long totalAppointments,

        long confirmedAppointments,

        long completedAppointments,

        int bookedMinutes,

        int availableMinutes

) {
}