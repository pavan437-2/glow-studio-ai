package com.glowstudio.backend.ai.rag.ingestion;

import com.glowstudio.backend.model.KnowledgeDocument;
import com.glowstudio.backend.model.KnowledgeDocumentStatus;
import com.glowstudio.backend.model.KnowledgeChunk;

import com.glowstudio.backend.repository.KnowledgeDocumentRepository;
import com.glowstudio.backend.repository.KnowledgeChunkRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class KnowledgeTransactionService {

    private final KnowledgeDocumentRepository
            documentRepository;

    private final KnowledgeChunkRepository
            chunkRepository;

    public KnowledgeTransactionService(

            KnowledgeDocumentRepository documentRepository,

            KnowledgeChunkRepository chunkRepository

    ) {

        this.documentRepository = documentRepository;

        this.chunkRepository = chunkRepository;
    }

    @Transactional
    public KnowledgeDocument completeIngestion(

            String documentId,

            List<KnowledgeChunk> chunks

    ) {

        KnowledgeDocument document =
                findDocument(documentId);

        if (document.getStatus()
                != KnowledgeDocumentStatus.PROCESSING) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Document is not in processing state"
            );
        }

        if (chunks == null || chunks.isEmpty()) {

            throw new IllegalArgumentException(
                    "Knowledge chunks cannot be empty"
            );
        }

        if (chunks.size() > 100) {

            throw new IllegalArgumentException(
                    "Too many knowledge chunks"
            );
        }

        if (chunkRepository.countByDocumentId(
                documentId) != 0) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Knowledge chunks already exist"
            );
        }

        for (int index = 0;
                index < chunks.size();
                index++) {

            KnowledgeChunk chunk = chunks.get(index);

            validateChunk(
                    document,
                    chunk,
                    index
            );

            chunk.setActive(true);
        }

        chunkRepository.insert(chunks);

        document.setChunkCount(chunks.size());

        document.setStatus(
                KnowledgeDocumentStatus.READY
        );

        document.setErrorMessage(null);

        document.setUpdatedAt(Instant.now());

        return documentRepository.save(document);
    }

    @Transactional
    public KnowledgeDocument markFailed(

            String documentId,

            String errorMessage

    ) {

        KnowledgeDocument document =
                findDocument(documentId);

        // Never overwrite a successfully committed document.

        if (document.getStatus()
                != KnowledgeDocumentStatus.PROCESSING) {

            return document;
        }

        chunkRepository.deleteByDocumentId(
                documentId
        );

        document.setStatus(
                KnowledgeDocumentStatus.FAILED
        );

        document.setChunkCount(0);

        document.setErrorMessage(errorMessage);

        document.setUpdatedAt(Instant.now());

        return documentRepository.save(document);
    }

    @Transactional
    public void deleteDocument(
            String documentId) {

        KnowledgeDocument document =
                findDocument(documentId);

        if (document.getStatus()
                == KnowledgeDocumentStatus.PROCESSING) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Document is currently being processed"
            );
        }

        chunkRepository.deleteByDocumentId(
                documentId
        );

        documentRepository.delete(document);
    }

    private KnowledgeDocument findDocument(
            String documentId) {

        return documentRepository.findById(documentId)

                .orElseThrow(() ->

                        new ResponseStatusException(

                                HttpStatus.NOT_FOUND,

                                "Knowledge document not found"
                        )
                );
    }

    private void validateChunk(

            KnowledgeDocument document,

            KnowledgeChunk chunk,

            int expectedIndex

    ) {

        if (chunk == null

                || !document.getId().equals(
                        chunk.getDocumentId())

                || chunk.getChunkIndex()
                        != expectedIndex

                || chunk.getContent() == null

                || chunk.getContent().isBlank()

                || !document.getEmbeddingModel().equals(
                        chunk.getEmbeddingModel())

                || chunk.getEmbeddingDimensions()
                        != document.getEmbeddingDimensions()

                || chunk.getEmbedding() == null

                || chunk.getEmbedding().size()
                        != document.getEmbeddingDimensions()) {

            throw new IllegalArgumentException(
                    "Invalid knowledge chunk"
            );
        }

        for (Double value : chunk.getEmbedding()) {

            if (value == null
                    || !Double.isFinite(value)) {

                throw new IllegalArgumentException(
                        "Invalid embedding vector"
                );
            }
        }
    }
}