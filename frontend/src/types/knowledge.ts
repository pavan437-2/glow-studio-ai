export type KnowledgeDocumentType =
    | "FAQ"
    | "POLICY"
    | "PRICE_LIST"
    | "OTHER";

export type KnowledgeDocumentStatus =
    | "PROCESSING"
    | "READY"
    | "FAILED"
    | "DELETING";

export interface KnowledgeDocument {
    id: string;
    title: string;
    fileName: string;
    contentType: string;
    documentType: KnowledgeDocumentType;
    status: KnowledgeDocumentStatus;
    fileSize: number;
    chunkCount: number;
    embeddingModel: string;
    embeddingDimensions: number;
    errorMessage?: string | null;
    createdAt: string;
    updatedAt: string;
}

export interface KnowledgeChunk {
    id: string;
    documentId: string;
    chunkIndex: number;
    content: string;
    sourceTitle: string;
    sourceFileName: string;
    documentType: KnowledgeDocumentType;
    pageNumber: number | null;
    active: boolean;
    createdAt: string;
}

export interface KnowledgeUploadRequest {
    title: string;
    documentType: KnowledgeDocumentType;
    file: File;
}

export interface KnowledgeCitation {
    sourceId: string;
    documentId: string;
    title: string;
    fileName: string;
    pageNumber: number | null;
}