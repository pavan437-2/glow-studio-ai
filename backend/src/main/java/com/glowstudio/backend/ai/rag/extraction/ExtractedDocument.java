package com.glowstudio.backend.ai.rag.extraction;

import java.util.List;

public record ExtractedDocument(

        String fileName,

        String contentType,

        String contentHash,

        long fileSize,

        List<ExtractedSection> sections

) {
}