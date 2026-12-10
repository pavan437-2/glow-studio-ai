package com.glowstudio.backend.controller;

import com.glowstudio.backend.ai.rag.retrieval.KnowledgeRetrievalService;

import com.glowstudio.backend.dto.KnowledgeSearchRequest;
import com.glowstudio.backend.dto.KnowledgeSearchResponse;

import jakarta.validation.Valid;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@Profile("dev")
@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeSearchController {

    private final KnowledgeRetrievalService
            retrievalService;

    public KnowledgeSearchController(

            KnowledgeRetrievalService retrievalService

    ) {

        this.retrievalService = retrievalService;
    }

    @PostMapping("/search")
    public KnowledgeSearchResponse search(

            @Valid
            @RequestBody
            KnowledgeSearchRequest request

    ) {

        return retrievalService.search(

                request.query(),

                request.documentType()
        );
    }
}