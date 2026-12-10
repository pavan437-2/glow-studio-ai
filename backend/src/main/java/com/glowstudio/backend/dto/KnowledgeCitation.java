package com.glowstudio.backend.dto;

public record KnowledgeCitation(

        String sourceId,

        String documentId,

        String title,

        String fileName,

        Integer pageNumber

) {
}