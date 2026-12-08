package com.glowstudio.backend.dto;

import java.util.List;

public record BookingConflictResponse(

    String code,

    String message,

    String serviceId,

    String stylistId,

    String date,

    List<AvailableSlot> availableSlots

) {
}