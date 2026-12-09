package com.glowstudio.backend.dto;

public record BookingCredentialResponse(

        String appointmentId,

        String managementToken,

        String message

) {
}