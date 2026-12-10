package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.KnowledgeDocumentType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KnowledgeSearchRequest(

        @NotBlank(message = "Search query is required")
        @Size(
                max = 1000,
                message = "Search query is too long"
        )
        String query,

        KnowledgeDocumentType documentType

) {
}