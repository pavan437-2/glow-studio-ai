package com.glowstudio.backend.model;

import java.time.Instant;

public record VerifiedAppointment(

        String appointmentId,

        String credentialFingerprint,

        Instant verifiedAt,

        Instant expiresAt

) {
}
