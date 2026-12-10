package com.glowstudio.backend.dto;

import java.time.LocalDate;
import java.util.List;

public record WeekViewDayResponse(

        LocalDate date,

        boolean salonClosed,

        String closureReason,

        long totalAppointments,

        long confirmedAppointments,

        long completedAppointments,

        long cancelledAppointments,

        long noShowAppointments,

        List<DayViewAppointmentResponse> appointments

) {
}