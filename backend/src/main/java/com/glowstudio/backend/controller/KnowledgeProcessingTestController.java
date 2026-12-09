package com.glowstudio.backend.controller;

import com.glowstudio.backend.ai.rag.extraction.DocumentExtractionService;
import com.glowstudio.backend.ai.rag.extraction.ExtractedDocument;

import com.glowstudio.backend.ai.rag.chunking.TextChunk;
import com.glowstudio.backend.ai.rag.chunking.TextChunkingService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Profile("dev")
@RestController
@RequestMapping("/api/ai")
public class KnowledgeProcessingTestController {

    private final DocumentExtractionService
            extractionService;

    private final TextChunkingService
            chunkingService;

    public KnowledgeProcessingTestController(

            DocumentExtractionService extractionService,

            TextChunkingService chunkingService

    ) {

        this.extractionService = extractionService;

        this.chunkingService = chunkingService;
    }

    @PostMapping(

            value = "/test-document-processing",

            consumes = MediaType.MULTIPART_FORM_DATA_VALUE

    )
    public Map<String, Object> testDocumentProcessing(

            @RequestParam("file")
            MultipartFile file

    ) {

        ExtractedDocument document =
                extractionService.extract(file);

        List<TextChunk> chunks =
                chunkingService.chunk(document);

        return Map.of(

                "success", true,

                "fileName", document.fileName(),

                "contentType", document.contentType(),

                "contentHash", document.contentHash(),

                "fileSize", document.fileSize(),

                "sectionCount", document.sections().size(),

                "chunkCount", chunks.size(),

                "chunks", chunks
        );
    }
}