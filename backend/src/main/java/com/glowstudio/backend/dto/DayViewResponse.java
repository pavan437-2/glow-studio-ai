package com.glowstudio.backend.dto;

import java.time.LocalDate;
import java.util.List;

public record DayViewResponse(

        LocalDate date,

        String timeZone,

        int slotDurationMinutes,

        boolean salonClosed,

        String closureReason,

        DayViewStatsResponse stats,

        List<StylistDayViewResponse> stylists

) {
}