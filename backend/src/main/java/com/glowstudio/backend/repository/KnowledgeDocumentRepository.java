package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.KnowledgeDocument;
import com.glowstudio.backend.model.KnowledgeDocumentStatus;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface KnowledgeDocumentRepository
        extends MongoRepository<KnowledgeDocument, String> {

    Optional<KnowledgeDocument> findByContentHash(
            String contentHash
    );

    boolean existsByContentHash(
            String contentHash
    );

    List<KnowledgeDocument> findAllByOrderByCreatedAtDesc();

    List<KnowledgeDocument> findByStatus(
            KnowledgeDocumentStatus status
    );
}