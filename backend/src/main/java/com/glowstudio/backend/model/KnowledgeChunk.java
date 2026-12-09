package com.glowstudio.backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document(collection = "knowledge_chunks")
public class KnowledgeChunk {

    @Id
    private String id;

    private String documentId;

    private int chunkIndex;

    private String content;

    private String sourceTitle;

    private String sourceFileName;

    private KnowledgeDocumentType documentType;

    private Integer pageNumber;

    private String embeddingModel;

    private int embeddingDimensions;

    @JsonIgnore
    private List<Double> embedding;

    private boolean active;

    private Instant createdAt;

    public KnowledgeChunk() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public void setChunkIndex(int chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSourceTitle() {
        return sourceTitle;
    }

    public void setSourceTitle(String sourceTitle) {
        this.sourceTitle = sourceTitle;
    }

    public String getSourceFileName() {
        return sourceFileName;
    }

    public void setSourceFileName(
            String sourceFileName) {

        this.sourceFileName = sourceFileName;
    }

    public KnowledgeDocumentType getDocumentType() {
        return documentType;
    }

    public void setDocumentType(
            KnowledgeDocumentType documentType) {

        this.documentType = documentType;
    }

    public Integer getPageNumber() {
        return pageNumber;
    }

    public void setPageNumber(Integer pageNumber) {
        this.pageNumber = pageNumber;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public void setEmbeddingModel(
            String embeddingModel) {

        this.embeddingModel = embeddingModel;
    }

    public int getEmbeddingDimensions() {
        return embeddingDimensions;
    }

    public void setEmbeddingDimensions(
            int embeddingDimensions) {

        this.embeddingDimensions =
                embeddingDimensions;
    }

    public List<Double> getEmbedding() {
        return embedding;
    }

    public void setEmbedding(
            List<Double> embedding) {

        this.embedding = embedding;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}