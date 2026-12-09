package com.glowstudio.backend.service;

import com.glowstudio.backend.ai.rag.ingestion.KnowledgeTransactionService;

import com.glowstudio.backend.dto.KnowledgeDocumentResponse;
import com.glowstudio.backend.dto.KnowledgeChunkResponse;

import com.glowstudio.backend.model.KnowledgeDocument;

import com.glowstudio.backend.repository.KnowledgeDocumentRepository;
import com.glowstudio.backend.repository.KnowledgeChunkRepository;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class KnowledgeDocumentManager {

    private final KnowledgeDocumentRepository
            documentRepository;

    private final KnowledgeChunkRepository
            chunkRepository;

    private final KnowledgeTransactionService
            transactionService;

    public KnowledgeDocumentManager(

            KnowledgeDocumentRepository documentRepository,

            KnowledgeChunkRepository chunkRepository,

            KnowledgeTransactionService transactionService

    ) {

        this.documentRepository = documentRepository;

        this.chunkRepository = chunkRepository;

        this.transactionService = transactionService;
    }

    public List<KnowledgeDocumentResponse>
    getAllDocuments() {

        return documentRepository

                .findAllByOrderByCreatedAtDesc()

                .stream()

                .map(KnowledgeDocumentResponse::from)

                .toList();
    }

    public KnowledgeDocumentResponse getDocument(
            String documentId) {

        return KnowledgeDocumentResponse.from(

                findDocument(documentId)
        );
    }

    public List<KnowledgeChunkResponse> getChunks(
            String documentId) {

        findDocument(documentId);

        return chunkRepository

                .findByDocumentIdOrderByChunkIndexAsc(
                        documentId
                )

                .stream()

                .map(KnowledgeChunkResponse::from)

                .toList();
    }

    public void deleteDocument(
            String documentId) {

        try {

            transactionService.deleteDocument(
                    documentId
            );

        } catch (OptimisticLockingFailureException exception) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Document changed concurrently. Refresh and try again."
            );

        } catch (ResponseStatusException exception) {

            throw exception;

        } catch (RuntimeException exception) {

            throw new ResponseStatusException(

                    HttpStatus.SERVICE_UNAVAILABLE,

                    "Unable to verify document deletion. Refresh the document list."
            );
        }
    }

    private KnowledgeDocument findDocument(
            String documentId) {

        return documentRepository

                .findById(documentId)

                .orElseThrow(() ->

                        new ResponseStatusException(

                                HttpStatus.NOT_FOUND,

                                "Knowledge document not found"
                        )
                );
    }
}