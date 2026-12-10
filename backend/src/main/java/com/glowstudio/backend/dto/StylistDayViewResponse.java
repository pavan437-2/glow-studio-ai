package com.glowstudio.backend.dto;

import java.util.List;

public record StylistDayViewResponse(

        String stylistId,

        String stylistName,

        boolean working,

        String unavailableReason,

        List<DayViewSlotResponse> slots,

        List<DayViewAppointmentResponse> appointments

) {
}