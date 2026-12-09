package com.glowstudio.backend.ai.rag.chunking;

public record TextChunk(

        int chunkIndex,

        String content,

        Integer pageNumber

) {
}