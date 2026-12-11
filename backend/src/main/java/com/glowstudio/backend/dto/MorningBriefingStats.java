package com.glowstudio.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record MorningBriefingStats(

        LocalDate date,

        String timeZone,

        boolean salonClosed,

        String closureReason,

        long totalAppointments,

        long confirmedAppointments,

        long completedAppointments,

        long cancelledAppointments,

        long noShowAppointments,

        BigDecimal expectedRevenue,

        long totalStylists,

        long workingStylists,

        long unavailableStylists,

        String busiestStylist,

        long availableSlotUnits,

        long openHandovers,

        long inProgressHandovers,

        long pendingHandovers,

        List<StylistBriefingResponse> stylists

) {
}