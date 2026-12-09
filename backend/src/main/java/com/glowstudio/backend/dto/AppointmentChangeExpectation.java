package com.glowstudio.backend.dto;

import java.time.Instant;

public record AppointmentChangeExpectation(

        Instant originalStartTime,

        Instant originalEndTime,

        Instant originalUpdatedAt

) {
}