package com.glowstudio.backend.ai.rag.ingestion;

import com.glowstudio.backend.ai.client.GeminiEmbeddingClient;
import com.glowstudio.backend.ai.config.GeminiProperties;

import com.glowstudio.backend.ai.rag.extraction.DocumentExtractionService;
import com.glowstudio.backend.ai.rag.extraction.ExtractedDocument;

import com.glowstudio.backend.ai.rag.chunking.TextChunk;
import com.glowstudio.backend.ai.rag.chunking.TextChunkingService;

import com.glowstudio.backend.dto.KnowledgeDocumentResponse;

import com.glowstudio.backend.model.KnowledgeDocument;
import com.glowstudio.backend.model.KnowledgeDocumentType;
import com.glowstudio.backend.model.KnowledgeDocumentStatus;
import com.glowstudio.backend.model.KnowledgeChunk;

import com.glowstudio.backend.repository.KnowledgeDocumentRepository;

import com.mongodb.MongoException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class KnowledgeIngestionService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    KnowledgeIngestionService.class
            );

    private final DocumentExtractionService
            extractionService;

    private final TextChunkingService
            chunkingService;

    private final GeminiEmbeddingClient
            embeddingClient;

    private final GeminiProperties
            geminiProperties;

    private final KnowledgeDocumentRepository
            documentRepository;

    private final KnowledgeTransactionService
            transactionService;

    public KnowledgeIngestionService(

            DocumentExtractionService extractionService,

            TextChunkingService chunkingService,

            GeminiEmbeddingClient embeddingClient,

            GeminiProperties geminiProperties,

            KnowledgeDocumentRepository documentRepository,

            KnowledgeTransactionService transactionService

    ) {

        this.extractionService = extractionService;

        this.chunkingService = chunkingService;

        this.embeddingClient = embeddingClient;

        this.geminiProperties = geminiProperties;

        this.documentRepository = documentRepository;

        this.transactionService = transactionService;
    }

    public KnowledgeDocumentResponse uploadDocument(

            MultipartFile file,

            String title,

            KnowledgeDocumentType documentType

    ) {

        validateMetadata(
                title,
                documentType
        );

        // Step 1: Extract and validate document.

        ExtractedDocument extracted =
                extractionService.extract(file);

        // Step 2: Check for duplicate file.

        if (documentRepository.existsByContentHash(
                extracted.contentHash())) {

            throw duplicateDocument();
        }

        // Step 3: Generate text chunks.

        List<TextChunk> textChunks =
                chunkingService.chunk(extracted);

        // Step 4: Create PROCESSING document.

        KnowledgeDocument document =
                createDocument(

                        extracted,

                        title.trim(),

                        documentType
                );

        List<KnowledgeChunk> knowledgeChunks;

        // Step 5: Generate embeddings outside transaction.

        try {

            knowledgeChunks = generateChunks(

                    document,

                    textChunks
            );

        } catch (RuntimeException exception) {

            recordFailure(

                    document.getId(),

                    "Unable to generate document embeddings"
            );

            if (exception instanceof
                    ResponseStatusException responseException) {

                throw responseException;
            }

            throw new ResponseStatusException(

                    HttpStatus.SERVICE_UNAVAILABLE,

                    "Document embedding generation failed"
            );
        }

        // Step 6: Store chunks and activate document.

        try {

            KnowledgeDocument completed =
                    transactionService.completeIngestion(

                            document.getId(),

                            knowledgeChunks
                    );

            return KnowledgeDocumentResponse.from(
                    completed
            );

        } catch (RuntimeException exception) {

            if (hasMongoLabel(

                    exception,

                    "UnknownTransactionCommitResult"

            )) {

                return resolveUncertainCommit(
                        document.getId()
                );
            }

            if (hasMongoLabel(

                    exception,

                    "TransientTransactionError"

            )) {

                recordFailure(

                        document.getId(),

                        "Database transaction was interrupted"
                );

                throw new ResponseStatusException(

                        HttpStatus.SERVICE_UNAVAILABLE,

                        "Document processing was interrupted. Check document status."
                );
            }

            // Other database failures may also be uncertain.

            log.warn(

                    "Knowledge ingestion storage failed for document {}: {}",

                    document.getId(),

                    exception.getClass().getSimpleName()
            );

            return resolveUncertainCommit(
                    document.getId()
            );
        }
    }

    private KnowledgeDocument createDocument(

            ExtractedDocument extracted,

            String title,

            KnowledgeDocumentType documentType

    ) {

        Instant now = Instant.now();

        KnowledgeDocument document =
                new KnowledgeDocument();

        document.setId(
                UUID.randomUUID().toString()
        );

        document.setTitle(title);

        document.setFileName(
                extracted.fileName()
        );

        document.setContentType(
                extracted.contentType()
        );

        document.setDocumentType(
                documentType
        );

        document.setContentHash(
                extracted.contentHash()
        );

        document.setFileSize(
                extracted.fileSize()
        );

        document.setStatus(
                KnowledgeDocumentStatus.PROCESSING
        );

        document.setChunkCount(0);

        document.setEmbeddingModel(
                geminiProperties.embeddingModel()
        );

        document.setEmbeddingDimensions(
                geminiProperties.embeddingDimensions()
        );

        document.setCreatedAt(now);

        document.setUpdatedAt(now);

        try {

            return documentRepository.insert(
                    document
            );

        } catch (DuplicateKeyException exception) {

            throw duplicateDocument();
        }
    }

    private List<KnowledgeChunk> generateChunks(

            KnowledgeDocument document,

            List<TextChunk> textChunks

    ) {

        List<KnowledgeChunk> result =
                new ArrayList<>();

        for (TextChunk textChunk : textChunks) {

            List<Double> embedding =
                    embeddingClient.embedDocument(

                            textChunk.content(),

                            document.getTitle()
                    );

            KnowledgeChunk chunk =
                    new KnowledgeChunk();

            chunk.setId(
                    UUID.randomUUID().toString()
            );

            chunk.setDocumentId(
                    document.getId()
            );

            chunk.setChunkIndex(
                    textChunk.chunkIndex()
            );

            chunk.setContent(
                    textChunk.content()
            );

            chunk.setSourceTitle(
                    document.getTitle()
            );

            chunk.setSourceFileName(
                    document.getFileName()
            );

            chunk.setDocumentType(
                    document.getDocumentType()
            );

            chunk.setPageNumber(
                    textChunk.pageNumber()
            );

            chunk.setEmbeddingModel(
                    document.getEmbeddingModel()
            );

            chunk.setEmbeddingDimensions(
                    document.getEmbeddingDimensions()
            );

            chunk.setEmbedding(embedding);

            chunk.setActive(false);

            chunk.setCreatedAt(Instant.now());

            result.add(chunk);
        }

        return List.copyOf(result);
    }

    private KnowledgeDocumentResponse
    resolveUncertainCommit(String documentId) {

        try {

            KnowledgeDocument document =
                    documentRepository.findById(
                            documentId
                    ).orElse(null);

            if (document != null

                    && document.getStatus()
                            == KnowledgeDocumentStatus.READY) {

                return KnowledgeDocumentResponse.from(
                        document
                );
            }

        } catch (RuntimeException exception) {

            log.warn(

                    "Unable to reconcile knowledge document {}",

                    documentId
            );
        }

        throw new ResponseStatusException(

                HttpStatus.SERVICE_UNAVAILABLE,

                "Unable to verify document processing. Refresh the document list before retrying."
        );
    }

    private void recordFailure(

            String documentId,

            String message

    ) {

        try {

            transactionService.markFailed(

                    documentId,

                    message
            );

        } catch (RuntimeException exception) {

            log.warn(

                    "Unable to update failed knowledge document {}: {}",

                    documentId,

                    exception.getClass().getSimpleName()
            );
        }
    }

    private void validateMetadata(

            String title,

            KnowledgeDocumentType documentType

    ) {

        if (title == null

                || title.isBlank()

                || title.trim().length() > 150) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Document title must contain 1 to 150 characters"
            );
        }

        if (documentType == null) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Document type is required"
            );
        }
    }

    private ResponseStatusException duplicateDocument() {

        return new ResponseStatusException(

                HttpStatus.CONFLICT,

                "This document has already been uploaded"
        );
    }

    private boolean hasMongoLabel(

            Throwable exception,

            String label

    ) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof MongoException mongo

                    && mongo.hasErrorLabel(label)) {

                return true;
            }

            current = current.getCause();
        }

        return false;
    }
}