package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.AppointmentStatus;
import com.glowstudio.backend.model.BookingSource;

import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(

        String appointmentId,
        String customerName,
        String serviceName,
        String stylistName,
        Instant startTime,
        Instant endTime,
        int durationMinutes,
        BigDecimal price,
        AppointmentStatus status,
        BookingSource source,
        String message,
        String managementToken

) {

    public static BookingResponse from(
            Appointment appointment,
            String managementToken) {

        return new BookingResponse(

                appointment.getId(),
                appointment.getCustomerName(),
                appointment.getServiceName(),
                appointment.getStylistName(),
                appointment.getStartTime(),
                appointment.getEndTime(),
                appointment.getDurationMinutes(),
                appointment.getPrice(),
                appointment.getStatus(),
                appointment.getSource(),
                "Appointment booked successfully",
                managementToken
        );
    }
}