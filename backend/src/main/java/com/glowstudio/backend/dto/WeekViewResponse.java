package com.glowstudio.backend.dto;

import java.time.LocalDate;
import java.util.List;

public record WeekViewResponse(

        LocalDate weekStart,

        LocalDate weekEnd,

        String timeZone,

        long totalAppointments,

        long confirmedAppointments,

        long completedAppointments,

        long cancelledAppointments,

        long noShowAppointments,

        List<WeekViewDayResponse> days

) {
}