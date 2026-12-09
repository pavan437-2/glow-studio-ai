package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.dto.AppointmentDetailsResponse;
import com.glowstudio.backend.dto.BookingCredentialResponse;
import com.glowstudio.backend.dto.ConfirmActionRequest;
import com.glowstudio.backend.dto.ConfirmActionResponse;

import com.glowstudio.backend.model.ActionExecutionResult;
import com.glowstudio.backend.model.Appointment;
import com.glowstudio.backend.model.BookingSource;
import com.glowstudio.backend.model.ChatSession;
import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.PendingActionStatus;
import com.glowstudio.backend.model.PendingActionType;
import com.glowstudio.backend.model.VerifiedAppointment;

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
    //
    // Supports CREATE_BOOKING, CANCEL_BOOKING
    // and RESCHEDULE_BOOKING.

    @Transactional
    public ConfirmActionResponse reconcile(
            ConfirmActionRequest request
    ) {

        ChatSession session =
                transactionService.getValidSession(
                        request.sessionId()
                );

        PendingAction action =
                transactionService.getMatchingAction(

                        session,

                        request.actionId()
                );

        PendingActionStatus status =
                action.status();

        // A committed action result is the primary
        // evidence of successful execution.

        if (status == PendingActionStatus.CONFIRMED

                && action.executionResult() != null) {

            ActionExecutionResult result =
                    action.executionResult();

            if (action.type()
                    == PendingActionType.CREATE_BOOKING) {

                Appointment appointment =
                        appointmentRepository.findById(
                                result.appointmentId()
                        ).orElse(null);

                if (appointment == null

                        || appointment.getSource()
                                != BookingSource.AI_CHAT) {

                    return unknownResponse(action);
                }

                return new ConfirmActionResponse(

                        action.actionId(),

                        PendingActionStatus.CONFIRMED,

                        "Your booking was completed successfully.",

                        null,

                        buildAppointmentDetails(
                                appointment
                        )
                );
            }

            // Cancellation and rescheduling use
            // the committed appointment snapshot.

            if (result.appointment() == null) {

                return unknownResponse(action);
            }

            return new ConfirmActionResponse(

                    action.actionId(),

                    PendingActionStatus.CONFIRMED,

                    "The requested appointment operation was completed.",

                    null,

                    result.appointment()
            );
        }

        // Support older confirmed booking actions
        // created before executionResult was introduced.

        if (status == PendingActionStatus.CONFIRMED) {

            if (action.type()
                    != PendingActionType.CREATE_BOOKING) {

                return unknownResponse(action);
            }

            String appointmentId =
                    transactionService.buildAppointmentId(
                            action.actionId()
                    );

            Appointment appointment =
                    appointmentRepository.findById(
                            appointmentId
                    ).orElse(null);

            if (appointment == null

                    || appointment.getSource()
                            != BookingSource.AI_CHAT) {

                return unknownResponse(action);
            }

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

        boolean recoverable =

                status == PendingActionStatus.PROCESSING

                || status == PendingActionStatus.UNKNOWN;

        if (!recoverable) {

            return buildResponse(action);
        }

        // A result with an unresolved status indicates
        // an unexpected data inconsistency.

        if (action.executionResult() != null) {

            return unknownResponse(action);
        }

        // Additional protection for older booking actions.

        if (action.type()
                == PendingActionType.CREATE_BOOKING) {

            String appointmentId =
                    transactionService.buildAppointmentId(
                            action.actionId()
                    );

            Optional<Appointment> existing =
                    appointmentRepository.findById(
                            appointmentId
                    );

            if (existing.isPresent()) {

                // Appointment existence alone is not
                // sufficient to repair an inconsistent action.

                return unknownResponse(action);
            }
        }

        Instant now = Instant.now();

        Instant recoveryTime =
                session.getUpdatedAt()
                        .plus(RECOVERY_WAIT);

        if (now.isBefore(recoveryTime)) {

            return buildResponse(action);
        }

        // Atomically fence an unfinished operation.
        //
        // The original transaction must update this
        // same session document to commit successfully.

        session.setPendingAction(

                action.withStatus(
                        PendingActionStatus.FAILED
                )
        );

        session.setUpdatedAt(now);

        chatSessionRepository.save(session);

        return new ConfirmActionResponse(

                action.actionId(),

                PendingActionStatus.FAILED,

                "The previous operation did not complete. "
                        + "Please retrieve your appointment and try again.",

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

    // 4. Return a safe response when the operation
    // outcome cannot be reliably verified.

    private ConfirmActionResponse unknownResponse(
            PendingAction action
    ) {

        return new ConfirmActionResponse(

                action.actionId(),

                PendingActionStatus.UNKNOWN,

                "The operation outcome requires further verification. "
                        + "Please contact salon staff if the problem persists.",

                null,

                null
        );
    }

    // 5. Convert an internal action into a safe status response.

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