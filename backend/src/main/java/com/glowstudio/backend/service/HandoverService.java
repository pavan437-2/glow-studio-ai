package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.CreateHandoverRequest;
import com.glowstudio.backend.dto.CustomerHandoverResponse;
import com.glowstudio.backend.dto.HandoverResponse;
import com.glowstudio.backend.dto.HandoverStatsResponse;
import com.glowstudio.backend.dto.UpdateHandoverStatusRequest;

import com.glowstudio.backend.model.ChatSession;
import com.glowstudio.backend.model.HandoverRequest;
import com.glowstudio.backend.model.HandoverStatus;

import com.glowstudio.backend.repository.ChatSessionRepository;
import com.glowstudio.backend.repository.HandoverRequestRepository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class HandoverService {

    private static final List<HandoverStatus>
            ACTIVE_STATUSES = List.of(

                    HandoverStatus.OPEN,

                    HandoverStatus.IN_PROGRESS
            );

    private final HandoverRequestRepository
            handoverRepository;

    private final ChatSessionRepository
            chatSessionRepository;

    public HandoverService(

            HandoverRequestRepository handoverRepository,

            ChatSessionRepository chatSessionRepository

    ) {

        this.handoverRepository = handoverRepository;

        this.chatSessionRepository = chatSessionRepository;
    }

    // Create a customer support request.

    public CustomerHandoverResponse createHandover(
            CreateHandoverRequest request
    ) {

        if (!request.consent()) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Customer consent is required."
            );
        }

        String sessionId =
                request.sessionId().trim();

        validateSession(sessionId);

        // Check for an existing active request.

        Optional<HandoverRequest> existingRequest =

                findActiveRequest(sessionId);

        if (existingRequest.isPresent()) {

            return toCustomerResponse(

                    existingRequest.get(),

                    true
            );
        }

        Instant now = Instant.now();

        HandoverRequest handover =
                new HandoverRequest();

        handover.setSessionId(sessionId);

        handover.setCustomerName(
                request.customerName().trim()
        );

        handover.setCustomerPhone(
                request.customerPhone().trim()
        );

        handover.setCustomerEmail(
                normalizeOptional(request.customerEmail())
        );

        handover.setReason(
                request.reason()
        );

        handover.setSummary(
                request.summary().trim()
        );

        handover.setStatus(
                HandoverStatus.OPEN
        );

        handover.setAssignedTo(null);

        handover.setStaffNotes(null);

        handover.setCreatedAt(now);

        handover.setUpdatedAt(now);

        handover.setResolvedAt(null);

        try {

            HandoverRequest saved =
                    handoverRepository.insert(handover);

            return toCustomerResponse(

                    saved,

                    false
            );

        } catch (DuplicateKeyException exception) {

            // Handle concurrent requests from the same session.

            Optional<HandoverRequest> duplicate =

                    findActiveRequest(sessionId);

            if (duplicate.isPresent()) {

                return toCustomerResponse(

                        duplicate.get(),

                        true
                );
            }

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Request could not be created. Please retry."
            );
        }
    }

    // Validate the customer chat session.

    private void validateSession(
            String sessionId
    ) {

        ChatSession session =

                chatSessionRepository
                        .findById(sessionId)
                        .orElseThrow(() ->

                                new ResponseStatusException(

                                        HttpStatus.NOT_FOUND,

                                        "Chat session is invalid or expired."
                                )
                        );

        if (

                session.getExpiresAt() == null ||

                !session.getExpiresAt()
                        .isAfter(Instant.now())

        ) {

            throw new ResponseStatusException(

                    HttpStatus.GONE,

                    "Chat session has expired. Please start a new conversation."
            );
        }
    }

    // Find an existing active support request.

    private Optional<HandoverRequest> findActiveRequest(
            String sessionId
    ) {

        return handoverRepository

                .findFirstBySessionIdAndStatusInOrderByCreatedAtDesc(

                        sessionId,

                        ACTIVE_STATUSES
                );
    }

    // Retrieve all support requests.

    public List<HandoverResponse> getAllHandovers(
            HandoverStatus status
    ) {

        List<HandoverRequest> requests;

        if (status == null) {

            requests = handoverRepository
                    .findAllByOrderByCreatedAtDesc();

        } else {

            requests = handoverRepository
                    .findByStatusOrderByCreatedAtDesc(
                            status
                    );
        }

        return requests.stream()

                .map(this::toAdminResponse)

                .toList();
    }

    // Retrieve a single support request.

    public HandoverResponse getHandover(
            String requestId
    ) {

        return toAdminResponse(

                findRequest(requestId)
        );
    }

    // Update the status of a support request.

    public HandoverResponse updateStatus(

            String requestId,

            UpdateHandoverStatusRequest request

    ) {

        HandoverRequest handover =
                findRequest(requestId);

        HandoverStatus currentStatus =
                handover.getStatus();

        HandoverStatus newStatus =
                request.status();

        validateStatusTransition(

                currentStatus,

                newStatus
        );

        String assignedTo =
                handover.getAssignedTo();

        if (request.assignedTo() != null) {

            assignedTo = normalizeOptional(
                    request.assignedTo()
            );
        }

        if (

                newStatus == HandoverStatus.IN_PROGRESS &&

                assignedTo == null

        ) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Assign a staff member before starting the request."
            );
        }

        handover.setAssignedTo(assignedTo);

        if (request.staffNotes() != null) {

            handover.setStaffNotes(

                    normalizeOptional(
                            request.staffNotes()
                    )
            );
        }

        handover.setStatus(newStatus);

        Instant now = Instant.now();

        handover.setUpdatedAt(now);

        if (newStatus == HandoverStatus.RESOLVED) {

            handover.setResolvedAt(now);
        }

        try {

            HandoverRequest updated =
                    handoverRepository.save(handover);

            return toAdminResponse(updated);

        } catch (
                OptimisticLockingFailureException exception
        ) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "This request was updated by another staff member. Refresh and try again."
            );
        }
    }

    // Validate allowed status transitions.

    private void validateStatusTransition(

            HandoverStatus currentStatus,

            HandoverStatus newStatus

    ) {

        if (newStatus == null) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Status is required."
            );
        }

        if (currentStatus == HandoverStatus.RESOLVED) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Resolved requests cannot be modified."
            );
        }

        // Allow staff to update notes or assignment
        // without changing the current status.

        if (currentStatus == newStatus) {

            return;
        }

        boolean allowed = switch (currentStatus) {

            case OPEN ->

                    newStatus == HandoverStatus.IN_PROGRESS ||

                    newStatus == HandoverStatus.RESOLVED;

            case IN_PROGRESS ->

                    newStatus == HandoverStatus.RESOLVED;

            case RESOLVED -> false;
        };

        if (!allowed) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Invalid handover status transition."
            );
        }
    }

    // Retrieve dashboard statistics.

    public HandoverStatsResponse getStats() {

        long open = handoverRepository
                .countByStatus(HandoverStatus.OPEN);

        long inProgress = handoverRepository
                .countByStatus(HandoverStatus.IN_PROGRESS);

        long resolved = handoverRepository
                .countByStatus(HandoverStatus.RESOLVED);

        return new HandoverStatsResponse(

                open + inProgress + resolved,

                open,

                inProgress,

                resolved
        );
    }

    // Find a request by ID.

    private HandoverRequest findRequest(
            String requestId
    ) {

        return handoverRepository

                .findById(requestId)

                .orElseThrow(() ->

                        new ResponseStatusException(

                                HttpStatus.NOT_FOUND,

                                "Handover request not found."
                        )
                );
    }

    // Convert database model into customer response.

    private CustomerHandoverResponse toCustomerResponse(

            HandoverRequest handover,

            boolean alreadyExists

    ) {

        String message = alreadyExists

                ? "You already have an active support request."

                : "Your support request has been submitted. Our salon team can review it.";

        return new CustomerHandoverResponse(

                handover.getId(),

                handover.getStatus(),

                alreadyExists,

                message,

                handover.getCreatedAt()
        );
    }

    // Convert database model into admin response.

    private HandoverResponse toAdminResponse(
            HandoverRequest handover
    ) {

        return new HandoverResponse(

                handover.getId(),

                handover.getCustomerName(),

                handover.getCustomerPhone(),

                handover.getCustomerEmail(),

                handover.getReason(),

                handover.getSummary(),

                handover.getStatus(),

                handover.getAssignedTo(),

                handover.getStaffNotes(),

                handover.getCreatedAt(),

                handover.getUpdatedAt(),

                handover.getResolvedAt()
        );
    }

    // Normalize optional text fields.

    private String normalizeOptional(
            String value
    ) {

        if (value == null || value.isBlank()) {

            return null;
        }

        return value.trim();
    }
}