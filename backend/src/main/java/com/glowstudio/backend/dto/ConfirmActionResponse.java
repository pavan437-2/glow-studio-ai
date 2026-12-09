package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.PendingActionStatus;

public record ConfirmActionResponse(

        String actionId,

        PendingActionStatus status,

        String message,

        BookingResponse booking,

        AppointmentDetailsResponse appointment

) {
}