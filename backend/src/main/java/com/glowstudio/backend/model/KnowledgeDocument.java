package com.glowstudio.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "knowledge_documents")
public class KnowledgeDocument {

    @Id
    private String id;

    @Version
    private Long version;

    private String title;

    private String fileName;

    private String contentType;

    private KnowledgeDocumentType documentType;

    private KnowledgeDocumentStatus status;

    private String contentHash;

    private long fileSize;

    private int chunkCount;

    private String embeddingModel;

    private int embeddingDimensions;

    private String errorMessage;

    private Instant createdAt;

    private Instant updatedAt;

    public KnowledgeDocument() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public KnowledgeDocumentType getDocumentType() {
        return documentType;
    }

    public void setDocumentType(
            KnowledgeDocumentType documentType) {

        this.documentType = documentType;
    }

    public KnowledgeDocumentStatus getStatus() {
        return status;
    }

    public void setStatus(
            KnowledgeDocumentStatus status) {

        this.status = status;
    }

    public String getContentHash() {
        return contentHash;
    }

    public void setContentHash(String contentHash) {
        this.contentHash = contentHash;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public void setChunkCount(int chunkCount) {
        this.chunkCount = chunkCount;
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

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}