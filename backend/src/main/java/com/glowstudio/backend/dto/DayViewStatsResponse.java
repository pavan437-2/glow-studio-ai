package com.glowstudio.backend.dto;

import java.math.BigDecimal;

public record DayViewStatsResponse(

        long totalAppointments,

        long confirmedAppointments,

        long completedAppointments,

        long cancelledAppointments,

        long otherAppointments,

        BigDecimal expectedRevenue,

        BigDecimal completedServiceValue

) {
}