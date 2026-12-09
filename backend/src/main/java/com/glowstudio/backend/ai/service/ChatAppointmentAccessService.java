package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.dto.AppointmentDetailsResponse;
import com.glowstudio.backend.dto.VerifiedAppointmentResponse;
import com.glowstudio.backend.dto.VerifyChatAppointmentRequest;

import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.ChatSession;
import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.PendingActionStatus;
import com.glowstudio.backend.model.VerifiedAppointment;

import com.glowstudio.backend.repository.AppointmentRepository;
import com.glowstudio.backend.repository.ChatSessionRepository;

import com.glowstudio.backend.service.BookingTokenService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;

@Service
public class ChatAppointmentAccessService {

    private static final Duration ACCESS_DURATION =
            Duration.ofMinutes(15);

    private final ChatSessionRepository
            chatSessionRepository;

    private final AppointmentRepository
            appointmentRepository;

    private final BookingTokenService
            bookingTokenService;

    public ChatAppointmentAccessService(

            ChatSessionRepository chatSessionRepository,

            AppointmentRepository appointmentRepository,

            BookingTokenService bookingTokenService

    ) {

        this.chatSessionRepository =
                chatSessionRepository;

        this.appointmentRepository =
                appointmentRepository;

        this.bookingTokenService =
                bookingTokenService;
    }

    // Verify an appointment using its management token.

    @Transactional
    public VerifiedAppointmentResponse verifyAppointment(
            VerifyChatAppointmentRequest request
    ) {

        ChatSession session =
                getValidSession(
                        request.sessionId()
                );

        ensureNoUnresolvedAction(session);

        Appointment appointment =
                appointmentRepository.findById(
                        request.appointmentId()
                )

                .orElseThrow(
                        this::invalidCredentials
                );

        String storedHash =
                appointment.getManagementTokenHash();

        if (storedHash == null
                || storedHash.isBlank()) {

            throw invalidCredentials();
        }

        String suppliedHash =
                bookingTokenService.hashToken(
                        request.managementToken()
                );

        if (!secureEquals(
                storedHash,
                suppliedHash
        )) {

            throw invalidCredentials();
        }

        Instant now = Instant.now();

        Instant accessExpiry =
                now.plus(ACCESS_DURATION);

        // Authorization cannot outlive the chat session.

        if (accessExpiry.isAfter(
                session.getExpiresAt()
        )) {

            accessExpiry =
                    session.getExpiresAt();
        }

        VerifiedAppointment verifiedAppointment =
                new VerifiedAppointment(

                        appointment.getId(),

                        bookingTokenService.hashToken(
                                storedHash
                        ),

                        now,

                        accessExpiry
                );

        session.setVerifiedAppointment(
                verifiedAppointment
        );

        session.setUpdatedAt(now);

        chatSessionRepository.save(session);

        return new VerifiedAppointmentResponse(

                true,

                buildAppointmentDetails(
                        appointment
                ),

                accessExpiry,

                "Appointment verified successfully."
        );
    }

    // Retrieve an appointment already authorized
    // for this chat session.

    public Appointment requireVerifiedAppointment(
            ChatSession session
    ) {

        Instant now = Instant.now();

        if (!session.getExpiresAt().isAfter(now)) {

            throw new ResponseStatusException(

                    HttpStatus.GONE,

                    "Chat session has expired"
            );
        }

        VerifiedAppointment verified =
                session.getVerifiedAppointment();

        if (verified == null

                || !verified.expiresAt()
                        .isAfter(now)) {

            throw new ResponseStatusException(

                    HttpStatus.FORBIDDEN,

                    "Please verify your appointment first"
            );
        }

        Appointment appointment =
                appointmentRepository.findById(
                        verified.appointmentId()
                )

                .orElseThrow(
                        this::invalidCredentials
                );

        String currentHash =
                appointment.getManagementTokenHash();

        if (currentHash == null
                || currentHash.isBlank()) {

            throw invalidCredentials();
        }

        String currentFingerprint =
                bookingTokenService.hashToken(
                        currentHash
                );

        if (!secureEquals(

                verified.credentialFingerprint(),

                currentFingerprint

        )) {

            throw new ResponseStatusException(

                    HttpStatus.FORBIDDEN,

                    "Appointment credentials have changed. "
                            + "Please verify your appointment again."
            );
        }

        return appointment;
    }

    // Retrieve a valid chat session.

    private ChatSession getValidSession(
            String sessionId
    ) {

        ChatSession session =
                chatSessionRepository.findById(
                        sessionId
                )

                .orElseThrow(() ->
                        new ResponseStatusException(

                                HttpStatus.NOT_FOUND,

                                "Chat session not found or expired"
                        )
                );

        if (!session.getExpiresAt()
                .isAfter(Instant.now())) {

            throw new ResponseStatusException(

                    HttpStatus.GONE,

                    "Chat session has expired"
            );
        }

        return session;
    }

    // Prevent switching appointments while another
    // appointment action is awaiting resolution.

    private void ensureNoUnresolvedAction(
            ChatSession session
    ) {

        PendingAction action =
                session.getPendingAction();

        if (action == null) {

            return;
        }

        boolean pending =

                action.status()
                        == PendingActionStatus.PENDING

                && action.expiresAt()
                        .isAfter(Instant.now());

        boolean processing =

                action.status()
                        == PendingActionStatus.PROCESSING;

        boolean unknown =

                action.status()
                        == PendingActionStatus.UNKNOWN;

        if (pending || processing || unknown) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Resolve the existing appointment action "
                            + "before verifying another appointment"
            );
        }
    }

    // Return safe appointment details.

    private AppointmentDetailsResponse
            buildAppointmentDetails(
                    Appointment appointment
            ) {

        return new AppointmentDetailsResponse(

                appointment.getId(),

                appointment.getCustomerName(),

                appointment.getServiceId(),

                appointment.getServiceName(),

                appointment.getStylistId(),

                appointment.getStylistName(),

                appointment.getStartTime(),

                appointment.getEndTime(),

                appointment.getDurationMinutes(),

                appointment.getPrice(),

                appointment.getStatus().name(),

                appointment.getSource().name(),

                "Appointment verified successfully"
        );
    }

    // Compare credentials without ordinary
    // string comparison timing differences.

    private boolean secureEquals(

            String first,

            String second

    ) {

        if (first == null || second == null) {

            return false;
        }

        return MessageDigest.isEqual(

                first.getBytes(
                        StandardCharsets.UTF_8
                ),

                second.getBytes(
                        StandardCharsets.UTF_8
                )
        );
    }

    private ResponseStatusException invalidCredentials() {

        return new ResponseStatusException(

                HttpStatus.NOT_FOUND,

                "Appointment not found or invalid credentials"
        );
    }
}