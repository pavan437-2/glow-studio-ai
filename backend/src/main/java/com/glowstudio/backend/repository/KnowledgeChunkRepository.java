package com.glowstudio.backend.repository;

import com.glowstudio.backend.model.KnowledgeChunk;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface KnowledgeChunkRepository
        extends MongoRepository<KnowledgeChunk, String> {

    List<KnowledgeChunk>
    findByDocumentIdOrderByChunkIndexAsc(
            String documentId
    );

    long countByDocumentId(
            String documentId
    );

    void deleteByDocumentId(
            String documentId
    );
}