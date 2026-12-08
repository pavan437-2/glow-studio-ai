package com.glowstudio.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public record AvailabilityResponse(

    String serviceId,

    String serviceName,

    String stylistId,

    String stylistName,

    String date,

    String timezone,

    int durationMinutes,

    BigDecimal price,

    String message,

    List<AvailableSlot> slots

) {
}