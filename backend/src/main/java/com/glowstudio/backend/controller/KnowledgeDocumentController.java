package com.glowstudio.backend.controller;

import com.glowstudio.backend.ai.rag.ingestion.KnowledgeIngestionService;

import com.glowstudio.backend.dto.KnowledgeDocumentResponse;
import com.glowstudio.backend.dto.KnowledgeChunkResponse;

import com.glowstudio.backend.model.KnowledgeDocumentType;

import com.glowstudio.backend.service.KnowledgeDocumentManager;

import org.springframework.context.annotation.Profile;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Profile("dev")
@RestController
@RequestMapping("/api/knowledge/documents")
public class KnowledgeDocumentController {

    private final KnowledgeIngestionService
            ingestionService;

    private final KnowledgeDocumentManager
            documentManager;

    public KnowledgeDocumentController(

            KnowledgeIngestionService ingestionService,

            KnowledgeDocumentManager documentManager

    ) {

        this.ingestionService = ingestionService;

        this.documentManager = documentManager;
    }

    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public KnowledgeDocumentResponse uploadDocument(

            @RequestParam("file")
            MultipartFile file,

            @RequestParam("title")
            String title,

            @RequestParam("documentType")
            KnowledgeDocumentType documentType

    ) {

        return ingestionService.uploadDocument(

                file,

                title,

                documentType
        );
    }

    @GetMapping
    public List<KnowledgeDocumentResponse>
    getAllDocuments() {

        return documentManager.getAllDocuments();
    }

    @GetMapping("/{documentId}")
    public KnowledgeDocumentResponse getDocument(

            @PathVariable String documentId

    ) {

        return documentManager.getDocument(
                documentId
        );
    }

    @GetMapping("/{documentId}/chunks")
    public List<KnowledgeChunkResponse> getChunks(

            @PathVariable String documentId

    ) {

        return documentManager.getChunks(
                documentId
        );
    }

    @DeleteMapping("/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDocument(

            @PathVariable String documentId

    ) {

        documentManager.deleteDocument(
                documentId
        );
    }
}