package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.dto.AppointmentDetailsResponse;
import com.glowstudio.backend.dto.BookingCredentialResponse;
import com.glowstudio.backend.dto.ConfirmActionRequest;
import com.glowstudio.backend.dto.ConfirmActionResponse;

import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.BookingSource;
import com.glowstudio.backend.model.ChatSession;
import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.PendingActionStatus;
import com.glowstudio.backend.model.PendingActionType;

import com.glowstudio.backend.repository.AppointmentRepository;
import com.glowstudio.backend.repository.ChatSessionRepository;

import com.glowstudio.backend.service.BookingTokenService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class ChatActionRecoveryService {

    private static final Duration RECOVERY_WAIT =
            Duration.ofMinutes(2);

    private final ChatSessionRepository
            chatSessionRepository;

    private final AppointmentRepository
            appointmentRepository;

    private final ChatActionTransactionService
            transactionService;

    private final BookingTokenService
            bookingTokenService;

    public ChatActionRecoveryService(

            ChatSessionRepository chatSessionRepository,

            AppointmentRepository appointmentRepository,

            ChatActionTransactionService transactionService,

            BookingTokenService bookingTokenService

    ) {

        this.chatSessionRepository =
                chatSessionRepository;

        this.appointmentRepository =
                appointmentRepository;

        this.transactionService =
                transactionService;

        this.bookingTokenService =
                bookingTokenService;
    }

    // 1. Reconcile an existing appointment action.

    @Transactional
    public ConfirmActionResponse reconcile(
            ConfirmActionRequest request
    ) {

        // Validate the session.

        ChatSession session =
                transactionService.getValidSession(
                        request.sessionId()
                );

        // Validate the action.

        PendingAction action =
                transactionService.getMatchingAction(

                        session,

                        request.actionId()
                );

        if (action.type()
                != PendingActionType.CREATE_BOOKING) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Unsupported appointment action"
            );
        }

        PendingActionStatus status =
                action.status();

        // Only reconcile actions that may
        // have executed a booking transaction.

        boolean recoverable =
                status == PendingActionStatus.PROCESSING

                || status == PendingActionStatus.UNKNOWN

                || status == PendingActionStatus.CONFIRMED;

        if (!recoverable) {

            return buildResponse(action);
        }

        // Generate the same deterministic ID
        // used during appointment creation.

        String appointmentId =
                transactionService.buildAppointmentId(
                        action.actionId()
                );

        // Check whether the appointment exists.

        Optional<Appointment> existingAppointment =
                appointmentRepository.findById(
                        appointmentId
                );

        if (existingAppointment.isPresent()) {

            Appointment appointment =
                    existingAppointment.get();

            if (appointment.getSource()
                    != BookingSource.AI_CHAT) {

                throw new ResponseStatusException(

                        HttpStatus.CONFLICT,

                        "Appointment recovery requires staff assistance"
                );
            }

            // Reconcile the session status.

            if (status != PendingActionStatus.CONFIRMED) {

                session.setPendingAction(

                        action.withStatus(
                                PendingActionStatus.CONFIRMED
                        )
                );

                session.setUpdatedAt(
                        Instant.now()
                );

                chatSessionRepository.save(
                        session
                );
            }

            // Return existing appointment details.
            // Never rotate the management token here.

            return new ConfirmActionResponse(

                    action.actionId(),

                    PendingActionStatus.CONFIRMED,

                    "Your existing appointment was found.",

                    null,

                    buildAppointmentDetails(
                            appointment
                    )
            );
        }

        // A confirmed action without an appointment
        // is an unexpected data inconsistency.

        if (status == PendingActionStatus.CONFIRMED) {

            return new ConfirmActionResponse(

                    action.actionId(),

                    PendingActionStatus.UNKNOWN,

                    "The appointment record could not be verified. "
                            + "Please contact salon staff.",

                    null,

                    null
            );
        }

        // Allow an active transaction time to finish.

        Instant now = Instant.now();

        Instant recoveryTime =
                session.getUpdatedAt()
                        .plus(RECOVERY_WAIT);

        if (now.isBefore(recoveryTime)) {

            return buildResponse(action);
        }

        // Invalidate a stale unfinished action.
        //
        // This write must commit in the same transaction
        // as the appointment lookup.
        //
        // The original booking transaction also writes
        // this session document. Both cannot successfully
        // commit conflicting changes.

        PendingAction failedAction =
                action.withStatus(
                        PendingActionStatus.FAILED
                );

        session.setPendingAction(
                failedAction
        );

        session.setUpdatedAt(now);

        chatSessionRepository.save(
                session
        );

        return new ConfirmActionResponse(

                action.actionId(),

                PendingActionStatus.FAILED,

                "The previous booking did not complete. "
                        + "Please prepare a new appointment.",

                null,

                null
        );
    }

    // 2. Explicitly recover booking management credentials.

    @Transactional
    public BookingCredentialResponse recoverCredentials(
            ConfirmActionRequest request
    ) {

        // Validate the session.

        ChatSession session =
                transactionService.getValidSession(
                        request.sessionId()
                );

        // Validate the action.

        PendingAction action =
                transactionService.getMatchingAction(

                        session,

                        request.actionId()
                );

        // Only allow confirmed booking actions.

        if (action.type()
                != PendingActionType.CREATE_BOOKING

                || action.status()
                        != PendingActionStatus.CONFIRMED) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Only confirmed booking actions "
                            + "can recover credentials"
            );
        }

        // Retrieve the existing appointment.

        String appointmentId =
                transactionService.buildAppointmentId(
                        action.actionId()
                );

        Appointment appointment =
                appointmentRepository.findById(
                        appointmentId
                )

                .orElseThrow(() ->
                        new ResponseStatusException(

                                HttpStatus.NOT_FOUND,

                                "Appointment not found"
                        )
                );

        if (appointment.getSource()
                != BookingSource.AI_CHAT) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Credential recovery is unavailable"
            );
        }

        // Generate a new management token.

        String newManagementToken =
                bookingTokenService.generateToken();

        // Replace the existing token hash.
        // Never store the raw management token.

        appointment.setManagementTokenHash(

                bookingTokenService.hashToken(
                        newManagementToken
                )
        );

        Instant now = Instant.now();

        appointment.setUpdatedAt(now);

        appointmentRepository.save(
                appointment
        );

        // Update the session inside the same transaction.
        // This also protects against conflicting session updates.

        session.setUpdatedAt(now);

        chatSessionRepository.save(
                session
        );

        // Return the new raw token only to the customer.

        return new BookingCredentialResponse(

                appointment.getId(),

                newManagementToken,

                "New booking management credentials generated. "
                        + "Your previous management token is no longer valid."
        );
    }

    // 3. Convert an appointment into a safe details response.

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

                "Existing appointment retrieved successfully"
        );
    }

    // 4. Convert an internal action into a safe status response.

    private ConfirmActionResponse buildResponse(
            PendingAction action
    ) {

        PendingActionStatus status =
                action.status();

        if (status == PendingActionStatus.PENDING

                && !action.expiresAt()
                        .isAfter(Instant.now())) {

            status = PendingActionStatus.EXPIRED;
        }

        String message = switch (status) {

            case PENDING ->
                    "Appointment is awaiting confirmation.";

            case PROCESSING ->
                    "Appointment confirmation is being processed.";

            case CONFIRMED ->
                    "Appointment has already been booked.";

            case REJECTED ->
                    "The prepared appointment was rejected.";

            case EXPIRED ->
                    "The confirmation window has expired.";

            case FAILED ->
                    "The appointment could not be completed. "
                            + "Please prepare a new appointment.";

            case UNKNOWN ->
                    "The booking outcome is not yet verified. "
                            + "Please check again shortly.";
        };

        return new ConfirmActionResponse(

                action.actionId(),

                status,

                message,

                null,

                null
        );
    }
}