package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.dto.BookingCredentialResponse;
import com.glowstudio.backend.dto.BookingResponse;
import com.glowstudio.backend.dto.ConfirmActionRequest;
import com.glowstudio.backend.dto.ConfirmActionResponse;

import com.glowstudio.backend.exception.BookingConflictException;

import com.glowstudio.backend.model.ChatSession;
import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.PendingActionStatus;

import com.mongodb.MongoException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
public class ChatActionManager {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    ChatActionManager.class
            );

    private static final int MAX_ATTEMPTS = 3;

    private final ChatActionTransactionService transactionService;

    private final ChatActionRecoveryService recoveryService;

    public ChatActionManager(

            ChatActionTransactionService transactionService,

            ChatActionRecoveryService recoveryService

    ) {

        this.transactionService =
                transactionService;

        this.recoveryService =
                recoveryService;
    }

    // 1. Confirm a prepared appointment.

    public ConfirmActionResponse confirm(
            ConfirmActionRequest request
    ) {

        ChatSession session =
                transactionService.getValidSession(
                        request.sessionId()
                );

        PendingAction existingAction =
                transactionService.getMatchingAction(
                        session,
                        request.actionId()
                );

        // Do not execute previously processed actions.
        // Reconcile their current booking status instead.

        if (existingAction.status()
                != PendingActionStatus.PENDING) {

            return getStatus(request);
        }

        PendingAction claimedAction;

        try {

            claimedAction =
                    transactionService.claimAction(
                            request
                    );

        } catch (OptimisticLockingFailureException exception) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Appointment action changed. Check its status."
            );
        }

        if (claimedAction.status()
                != PendingActionStatus.PROCESSING) {

            return buildStatusResponse(
                    claimedAction
            );
        }

        // Retry the complete booking transaction
        // only for known transient failures.

        for (int attempt = 1;
             attempt <= MAX_ATTEMPTS;
             attempt++) {

            try {

                BookingResponse booking =
                        transactionService.executeBooking(
                                request
                        );

                return new ConfirmActionResponse(

                        request.actionId(),

                        PendingActionStatus.CONFIRMED,

                        "Your appointment has been booked successfully.",

                        booking,

                        null
                );

            } catch (RuntimeException exception) {

                // Unknown commit outcomes must never
                // be blindly retried.

                if (hasMongoLabel(
                        exception,
                        "UnknownTransactionCommitResult"
                )) {

                    return finishFailure(

                            request,

                            PendingActionStatus.UNKNOWN,

                            "The booking outcome could not be verified. "
                                    + "Please check its status before trying again."
                    );
                }

                // Retry known transient transaction failures.

                if (hasMongoLabel(
                        exception,
                        "TransientTransactionError"
                )) {

                    if (attempt < MAX_ATTEMPTS) {

                        continue;
                    }

                    return finishFailure(

                            request,

                            PendingActionStatus.FAILED,

                            "The booking could not be completed. "
                                    + "Please prepare a new appointment."
                    );
                }

                // Handle slot reservation conflicts.

                if (exception instanceof BookingConflictException
                        || exception instanceof DuplicateKeyException) {

                    return finishFailure(

                            request,

                            PendingActionStatus.FAILED,

                            "The selected appointment is no longer available. "
                                    + "Please choose another slot."
                    );
                }

                // Handle known backend validation failures.

                if (exception instanceof ResponseStatusException statusException
                        && statusException.getStatusCode().is4xxClientError()) {

                    return finishFailure(

                            request,

                            PendingActionStatus.FAILED,

                            statusException.getReason() == null

                                    ? "The appointment could not be confirmed."

                                    : statusException.getReason()
                    );
                }

                // Unexpected failures are treated conservatively.

                logger.warn(
                        "Unexpected AI booking failure: {}",
                        exception.getClass().getSimpleName()
                );

                return finishFailure(

                        request,

                        PendingActionStatus.UNKNOWN,

                        "The booking outcome could not be verified. "
                                + "Please check its status."
                );
            }
        }

        throw new IllegalStateException(
                "Booking attempts exhausted"
        );
    }

    // 2. Reject a prepared appointment.

    public ConfirmActionResponse reject(
            ConfirmActionRequest request
    ) {

        try {

            PendingAction action =
                    transactionService.rejectAction(
                            request
                    );

            return buildStatusResponse(action);

        } catch (OptimisticLockingFailureException exception) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Appointment action changed. Check its status."
            );
        }
    }

    // 3. Retrieve and reconcile appointment action status.

    public ConfirmActionResponse getStatus(
            ConfirmActionRequest request
    ) {

        for (int attempt = 1;
             attempt <= MAX_ATTEMPTS;
             attempt++) {

            try {

                return recoveryService.reconcile(
                        request
                );

            } catch (RuntimeException exception) {

                // Never blindly retry an uncertain commit.

                if (hasMongoLabel(

                        exception,

                        "UnknownTransactionCommitResult"

                )) {

                    break;
                }

                // Retry known transient transaction failures.

                boolean retryable =

                        exception instanceof
                                OptimisticLockingFailureException

                        || hasMongoLabel(

                                exception,

                                "TransientTransactionError"
                        );

                if (retryable
                        && attempt < MAX_ATTEMPTS) {

                    continue;
                }

                // Preserve validation errors.

                if (exception instanceof
                        ResponseStatusException) {

                    throw exception;
                }

                logger.warn(

                        "AI booking reconciliation failed: {}",

                        exception.getClass().getSimpleName()
                );

                break;
            }
        }

        return new ConfirmActionResponse(

                request.actionId(),

                PendingActionStatus.UNKNOWN,

                "The booking outcome could not be verified. "
                        + "Please check again shortly.",

                null,

                null
        );
    }

    // 4. Explicitly recover booking management credentials.
    //
    // Do not automatically retry token rotation after
    // an uncertain transaction outcome.

    public BookingCredentialResponse recoverCredentials(
            ConfirmActionRequest request
    ) {

        try {

            return recoveryService.recoverCredentials(
                    request
            );

        } catch (ResponseStatusException exception) {

            // Preserve known validation errors.

            throw exception;

        } catch (RuntimeException exception) {

            // Log only the exception type.
            // Never log raw management tokens.

            logger.warn(

                    "Booking credential recovery failed: {}",

                    exception.getClass().getSimpleName()
            );

            throw new ResponseStatusException(

                    HttpStatus.SERVICE_UNAVAILABLE,

                    "Credential recovery could not be verified. "
                            + "Please check the appointment status "
                            + "before requesting new credentials."
            );
        }
    }

    // 5. Persist a failure outcome without overwriting
    // an already confirmed appointment.

    private ConfirmActionResponse finishFailure(

            ConfirmActionRequest request,

            PendingActionStatus status,

            String message

    ) {

        try {

            PendingAction updatedAction =
                    transactionService.updateProcessingStatus(

                            request,

                            status
                    );

            if (updatedAction.status() != status) {

                return buildStatusResponse(
                        updatedAction
                );
            }

            return new ConfirmActionResponse(

                    request.actionId(),

                    status,

                    message,

                    null,

                    null
            );

        } catch (RuntimeException exception) {

            logger.warn(
                    "Unable to persist AI action outcome: {}",
                    exception.getClass().getSimpleName()
            );

            return new ConfirmActionResponse(

                    request.actionId(),

                    PendingActionStatus.UNKNOWN,

                    "The appointment outcome could not be verified. "
                            + "Please check its status.",

                    null,

                    null
            );
        }
    }

    // 6. Convert an internal action into a safe response.

    private ConfirmActionResponse buildStatusResponse(
            PendingAction action
    ) {

        PendingActionStatus status =
                action.status();

        if (status == PendingActionStatus.PENDING
                && !action.expiresAt().isAfter(Instant.now())) {

            status = PendingActionStatus.EXPIRED;
        }

        String message = switch (status) {

            case PENDING ->
                    "Appointment is awaiting confirmation.";

            case PROCESSING ->
                    "Appointment confirmation is being processed.";

            case CONFIRMED ->
                    "This appointment has already been booked.";

            case REJECTED ->
                    "The prepared appointment was rejected.";

            case EXPIRED ->
                    "The confirmation window has expired. "
                            + "Please prepare a new appointment.";

            case FAILED ->
                    "The appointment could not be completed. "
                            + "Please prepare a new appointment.";

            case UNKNOWN ->
                    "The appointment outcome could not be verified. "
                            + "Do not submit another booking until resolved.";
        };

        return new ConfirmActionResponse(

                action.actionId(),

                status,

                message,

                null,

                null
        );
    }

    // 7. Inspect MongoDB error labels.

    private boolean hasMongoLabel(

            Throwable exception,

            String label

    ) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof MongoException mongo) {

                if (mongo.hasErrorLabel(label)) {

                    return true;
                }
            }

            current = current.getCause();
        }

        return false;
    }
}