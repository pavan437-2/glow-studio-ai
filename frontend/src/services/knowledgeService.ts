import api from "./api";

import type {
    KnowledgeDocument,
    KnowledgeChunk,
    KnowledgeUploadRequest,
} from "../types/knowledge";

const BASE_URL = "/knowledge/documents";

// Retrieve all uploaded documents.

export async function getKnowledgeDocuments():
    Promise<KnowledgeDocument[]> {

    const response =
        await api.get<KnowledgeDocument[]>(BASE_URL);

    return response.data;
}

// Retrieve a single document.

export async function getKnowledgeDocument(
    documentId: string
): Promise<KnowledgeDocument> {

    const response =
        await api.get<KnowledgeDocument>(
            `${BASE_URL}/${encodeURIComponent(documentId)}`
        );

    return response.data;
}

// Upload a knowledge document.

export async function uploadKnowledgeDocument(
    request: KnowledgeUploadRequest,
    onProgress?: (progress: number) => void
): Promise<KnowledgeDocument> {

    const formData = new FormData();

    formData.append("file", request.file);
    formData.append("title", request.title);
    formData.append("documentType", request.documentType);

    const response =
        await api.post<KnowledgeDocument>(
            BASE_URL,
            formData,
            {
                timeout: 300000,

                onUploadProgress: (event) => {

                    if (event.total && onProgress) {

                        const progress = Math.round(
                            (event.loaded * 100) / event.total
                        );

                        onProgress(progress);
                    }
                },
            }
        );

    return response.data;
}

// Retrieve extracted document chunks.

export async function getKnowledgeChunks(
    documentId: string
): Promise<KnowledgeChunk[]> {

    const response =
        await api.get<KnowledgeChunk[]>(
            `${BASE_URL}/${encodeURIComponent(documentId)}/chunks`
        );

    return response.data;
}

// Delete a knowledge document.

export async function deleteKnowledgeDocument(
    documentId: string
): Promise<void> {

    await api.delete(
        `${BASE_URL}/${encodeURIComponent(documentId)}`
    );
}