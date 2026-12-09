package com.glowstudio.backend.ai.service;

import com.glowstudio.backend.dto.BookingExpectation;
import com.glowstudio.backend.dto.BookingRequest;
import com.glowstudio.backend.dto.BookingResponse;
import com.glowstudio.backend.dto.ConfirmActionRequest;

import com.glowstudio.backend.model.BookingSource;
import com.glowstudio.backend.model.ChatSession;
import com.glowstudio.backend.model.PendingAction;
import com.glowstudio.backend.model.PendingActionStatus;
import com.glowstudio.backend.model.PendingActionType;

import com.glowstudio.backend.repository.ChatSessionRepository;

import com.glowstudio.backend.service.BookingTransactionService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Duration;
import java.util.Map;

@Service
public class ChatActionTransactionService {

    private final ChatSessionRepository chatSessionRepository;

    private final BookingTransactionService bookingTransactionService;

    public ChatActionTransactionService(

            ChatSessionRepository chatSessionRepository,

            BookingTransactionService bookingTransactionService

    ) {

        this.chatSessionRepository =
                chatSessionRepository;

        this.bookingTransactionService =
                bookingTransactionService;
    }

    // Retrieve a valid session.

    public ChatSession getValidSession(String sessionId) {

        ChatSession session =
                chatSessionRepository.findById(sessionId)

                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Chat session not found or expired"
                                )
                        );

        if (!session.getExpiresAt().isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "Chat session has expired"
            );
        }

        return session;
    }

    // Validate that the requested action belongs
    // to the supplied chat session.

    public PendingAction getMatchingAction(

            ChatSession session,

            String actionId

    ) {

        PendingAction action =
                session.getPendingAction();

        if (action == null
                || !action.actionId().equals(actionId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Appointment action not found"
            );
        }

        return action;
    }

    // Claim a pending action using optimistic locking.
    // Only one concurrent confirmation can claim it.

    @Transactional
    public PendingAction claimAction(
            ConfirmActionRequest request
    ) {

        ChatSession session =
                getValidSession(
                        request.sessionId()
                );

        PendingAction action =
                getMatchingAction(
                        session,
                        request.actionId()
                );

        if (action.status()
                != PendingActionStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Appointment action is no longer pending"
            );
        }

        Instant now = Instant.now();

        if (!action.expiresAt().isAfter(now)) {

            PendingAction expiredAction =
                    action.withStatus(
                            PendingActionStatus.EXPIRED
                    );

            session.setPendingAction(expiredAction);

            session.setUpdatedAt(now);

            chatSessionRepository.save(session);

            return expiredAction;
        }

        if (action.type()
                != PendingActionType.CREATE_BOOKING) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported appointment action"
            );
        }

        PendingAction processingAction =
                action.withStatus(
                        PendingActionStatus.PROCESSING
                );

        session.setPendingAction(
                processingAction
        );

        session.setUpdatedAt(now);

        chatSessionRepository.save(session);

        return processingAction;
    }

    // Execute the actual appointment creation.
    //
    // Appointment creation, slot reservations and
    // action confirmation share one transaction.

    @Transactional
    public BookingResponse executeBooking(
            ConfirmActionRequest request
    ) {

        ChatSession session =
                getValidSession(
                        request.sessionId()
                );

        PendingAction action =
                getMatchingAction(
                        session,
                        request.actionId()
                );

        if (action.status()
                != PendingActionStatus.PROCESSING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Appointment action is not being processed"
            );
        }

        if (action.type()
                != PendingActionType.CREATE_BOOKING) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported appointment action"
            );
        }

        BookingRequest bookingRequest =
                buildBookingRequest(action);

        BookingExpectation expectation =
                buildBookingExpectation(action);

        // Use a stable appointment ID associated
        // with this particular action.

        String appointmentId =
                buildAppointmentId(
                        action.actionId()
                );

        // Join the existing transaction.
        // Do not call BookingManager's retry loop here.

        BookingResponse booking =
                bookingTransactionService.createBooking(

                        bookingRequest,

                        BookingSource.AI_CHAT,

                        expectation,

                        appointmentId
                );

        // Mark the action as confirmed inside
        // the same booking transaction.

        session.setPendingAction(

                action.withStatus(
                        PendingActionStatus.CONFIRMED
                )
        );

        Instant now = Instant.now();

        session.setUpdatedAt(now);

        session.setExpiresAt(
                now.plus(Duration.ofHours(24))
        );

        chatSessionRepository.save(session);

        return booking;
    }

    // Reject an appointment action.

    @Transactional
    public PendingAction rejectAction(
            ConfirmActionRequest request
    ) {

        ChatSession session =
                getValidSession(
                        request.sessionId()
                );

        PendingAction action =
                getMatchingAction(
                        session,
                        request.actionId()
                );

        // Repeated rejection is safe.

        if (action.status()
                == PendingActionStatus.REJECTED) {

            return action;
        }

        if (action.status()
                != PendingActionStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This appointment action cannot be rejected"
            );
        }

        PendingActionStatus newStatus =
                action.expiresAt().isAfter(Instant.now())

                        ? PendingActionStatus.REJECTED

                        : PendingActionStatus.EXPIRED;

        PendingAction updatedAction =
                action.withStatus(newStatus);

        session.setPendingAction(
                updatedAction
        );

        session.setUpdatedAt(
                Instant.now()
        );

        chatSessionRepository.save(session);

        return updatedAction;
    }

    // Update a processing action after a failure.
    // Never overwrite a successfully confirmed action.

    @Transactional
    public PendingAction updateProcessingStatus(

            ConfirmActionRequest request,

            PendingActionStatus newStatus

    ) {

        if (newStatus != PendingActionStatus.FAILED
                && newStatus != PendingActionStatus.UNKNOWN) {

            throw new IllegalArgumentException(
                    "Invalid processing status"
            );
        }

        ChatSession session =
                getValidSession(
                        request.sessionId()
                );

        PendingAction action =
                getMatchingAction(
                        session,
                        request.actionId()
                );

        if (action.status()
                != PendingActionStatus.PROCESSING) {

            return action;
        }

        PendingAction updatedAction =
                action.withStatus(newStatus);

        session.setPendingAction(
                updatedAction
        );

        session.setUpdatedAt(
                Instant.now()
        );

        chatSessionRepository.save(session);

        return updatedAction;
    }

    // Reconstruct the original booking request
    // using server-stored arguments.

    private BookingRequest buildBookingRequest(
            PendingAction action
    ) {

        Map<String, Object> arguments =
                action.arguments();

        return new BookingRequest(

                requireString(
                        arguments,
                        "customerName"
                ),

                requireString(
                        arguments,
                        "customerPhone"
                ),

                optionalString(
                        arguments,
                        "customerEmail"
                ),

                requireString(
                        arguments,
                        "serviceId"
                ),

                requireString(
                        arguments,
                        "stylistId"
                ),

                Instant.parse(
                        requireString(
                                arguments,
                                "startTime"
                        )
                ),

                optionalString(
                        arguments,
                        "notes"
                )
        );
    }

    // Reconstruct the price and duration
    // originally reviewed by the customer.

    private BookingExpectation buildBookingExpectation(
            PendingAction action
    ) {

        Map<String, Object> arguments =
                action.arguments();

        BigDecimal price =
                new BigDecimal(
                        requireString(
                                arguments,
                                "price"
                        )
                );

        Object durationValue =
                arguments.get("durationMinutes");

        if (!(durationValue instanceof Number duration)) {

            throw new IllegalStateException(
                    "Invalid stored appointment duration"
            );
        }

        Instant endTime =
                Instant.parse(
                        requireString(
                                arguments,
                                "endTime"
                        )
                );

        return new BookingExpectation(

                price,

                duration.intValue(),

                endTime
        );
    }

    // Generate a deterministic appointment ID.

    public String buildAppointmentId(
            String actionId
    ) {

        return "ai-" + actionId;
    }

    private String requireString(

            Map<String, Object> arguments,

            String key

    ) {

        Object value =
                arguments.get(key);

        if (!(value instanceof String text)
                || text.isBlank()) {

            throw new IllegalStateException(
                    "Missing stored booking argument: " + key
            );
        }

        return text;
    }

    private String optionalString(

            Map<String, Object> arguments,

            String key

    ) {

        Object value =
                arguments.get(key);

        if (value == null) {

            return null;
        }

        if (!(value instanceof String text)) {

            throw new IllegalStateException(
                    "Invalid stored booking argument: " + key
            );
        }

        return text.isBlank()
                ? null
                : text;
    }
}