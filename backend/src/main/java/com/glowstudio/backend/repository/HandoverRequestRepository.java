package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.HandoverRequest;
import com.glowstudio.backend.model.HandoverStatus;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface HandoverRequestRepository
        extends MongoRepository<HandoverRequest, String> {

    List<HandoverRequest>
    findAllByOrderByCreatedAtDesc();

    List<HandoverRequest>
    findByStatusOrderByCreatedAtDesc(
            HandoverStatus status
    );

    Optional<HandoverRequest>
    findFirstBySessionIdAndStatusInOrderByCreatedAtDesc(
            String sessionId,
            Collection<HandoverStatus> statuses
    );

    long countByStatus(
            HandoverStatus status
    );
}