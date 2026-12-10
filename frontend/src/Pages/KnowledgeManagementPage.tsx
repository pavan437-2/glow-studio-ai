import { useEffect, useRef, useState } from "react";

import type { SubmitEvent } from "react";

import {
    Database,
    UploadCloud,
    FileText,
    CheckCircle,
    AlertCircle,
    RefreshCw,
    Trash2,
    Eye,
    X,
    LoaderCircle,
} from "lucide-react";

import axios from "axios";

import type {
    KnowledgeDocument,
    KnowledgeDocumentType,
    KnowledgeChunk,
} from "../types/knowledge";

import {
    getKnowledgeDocuments,
    uploadKnowledgeDocument,
    getKnowledgeChunks,
    deleteKnowledgeDocument,
} from "../services/knowledgeService";

import "./KnowledgeManagementPage.css";

const MAX_FILE_SIZE = 5 * 1024 * 1024;

const DOCUMENT_TYPES: {
    value: KnowledgeDocumentType;
    label: string;
}[] = [
    { value: "FAQ", label: "FAQ" },
    { value: "POLICY", label: "Policy" },
    { value: "PRICE_LIST", label: "Price List" },
    { value: "OTHER", label: "Other" },
];

function getErrorMessage(error: unknown): string {

    if (axios.isAxiosError(error)) {

        const data = error.response?.data;

        if (typeof data?.detail === "string") {
            return data.detail;
        }

        if (typeof data?.message === "string") {
            return data.message;
        }

        if (error.response?.status === 409) {
            return "This document already exists or is currently busy.";
        }

        if (error.response?.status === 413) {
            return "The selected file is too large.";
        }

        if (error.code === "ECONNABORTED") {
            return "The request timed out. Refresh the document list before retrying.";
        }

        if (!error.response) {
            return "Unable to connect to the backend.";
        }
    }

    return "Something went wrong. Please try again.";
}

function formatFileSize(bytes: number): string {

    if (bytes < 1024) {
        return `${bytes} B`;
    }

    if (bytes < 1024 * 1024) {
        return `${(bytes / 1024).toFixed(1)} KB`;
    }

    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export default function KnowledgeManagementPage() {

    const [documents, setDocuments] =
        useState<KnowledgeDocument[]>([]);

    const [title, setTitle] = useState("");

    const [documentType, setDocumentType] =
        useState<KnowledgeDocumentType>("FAQ");

    const [file, setFile] =
        useState<File | null>(null);

    const [loading, setLoading] = useState(true);

    const [uploading, setUploading] = useState(false);

    const [uploadProgress, setUploadProgress] =
        useState(0);

    const [error, setError] = useState("");

    const [success, setSuccess] = useState("");

    const [deletingId, setDeletingId] =
        useState<string | null>(null);

    const [selectedDocument, setSelectedDocument] =
        useState<KnowledgeDocument | null>(null);

    const [chunks, setChunks] =
        useState<KnowledgeChunk[]>([]);

    const [loadingChunks, setLoadingChunks] =
        useState(false);

    const [chunkError, setChunkError] = useState("");

    const fileInputRef =
        useRef<HTMLInputElement>(null);

    const chunkRequestId = useRef(0);

    // Load documents when the page opens.

    useEffect(() => {

        let active = true;

        getKnowledgeDocuments()
            .then((data) => {

                if (active) {
                    setDocuments(data);
                }
            })
            .catch((err: unknown) => {

                if (active) {
                    setError(getErrorMessage(err));
                }
            })
            .finally(() => {

                if (active) {
                    setLoading(false);
                }
            });

        return () => {
            active = false;
        };

    }, []);

    // Refresh the document list.

    async function loadDocuments() {

        setLoading(true);

        try {

            const data = await getKnowledgeDocuments();

            setDocuments(data);

        } catch (err: unknown) {

            setError(getErrorMessage(err));

        } finally {

            setLoading(false);
        }
    }

    // Validate the selected file.

    function handleFileSelection(
        selectedFile: File | null
    ) {

        setError("");
        setSuccess("");

        if (!selectedFile) {

            setFile(null);
            return;
        }

        const extension =
            selectedFile.name
                .split(".")
                .pop()
                ?.toLowerCase();

        if (
            !extension ||
            !["pdf", "docx", "txt"].includes(extension)
        ) {

            setError(
                "Only PDF, DOCX and TXT files are supported."
            );

            setFile(null);

            if (fileInputRef.current) {
                fileInputRef.current.value = "";
            }

            return;
        }

        if (selectedFile.size > MAX_FILE_SIZE) {

            setError("File size must not exceed 5 MB.");

            setFile(null);

            if (fileInputRef.current) {
                fileInputRef.current.value = "";
            }

            return;
        }

        if (selectedFile.size === 0) {

            setError("The selected file is empty.");

            setFile(null);

            if (fileInputRef.current) {
                fileInputRef.current.value = "";
            }

            return;
        }

        setFile(selectedFile);

        // Automatically suggest a title.

        if (!title.trim()) {

            setTitle(
                selectedFile.name
                    .replace(/\.[^.]+$/, "")
                    .replace(/[-_]/g, " ")
            );
        }
    }

    // Upload the document.

    async function handleUpload(
        event: SubmitEvent<HTMLFormElement>
    ) {

        event.preventDefault();

        if (uploading || deletingId || loading) {
            return;
        }

        setError("");
        setSuccess("");

        if (!title.trim()) {

            setError("Please enter a document title.");
            return;
        }

        if (!file) {

            setError("Please select a document.");
            return;
        }

        setUploading(true);
        setUploadProgress(0);

        try {

            const uploaded =
                await uploadKnowledgeDocument(
                    {
                        title: title.trim(),
                        documentType,
                        file,
                    },
                    setUploadProgress
                );

            if (uploaded.status === "FAILED") {

                setError(
                    uploaded.errorMessage ||
                    "Document processing failed."
                );

            } else {

                setSuccess(
                    uploaded.status === "READY"
                        ? "Document processed successfully."
                        : "Document uploaded. Refresh to check its status."
                );
            }

            setTitle("");
            setDocumentType("FAQ");
            setFile(null);

            if (fileInputRef.current) {
                fileInputRef.current.value = "";
            }

        } catch (err: unknown) {

            setError(getErrorMessage(err));

        } finally {

            await loadDocuments();

            setUploading(false);
            setUploadProgress(0);
        }
    }

    // View document chunks.

    async function handleViewChunks(
        document: KnowledgeDocument
    ) {

        const requestId = ++chunkRequestId.current;

        setSelectedDocument(document);
        setChunks([]);
        setChunkError("");
        setLoadingChunks(true);

        try {

            const data =
                await getKnowledgeChunks(document.id);

            if (requestId === chunkRequestId.current) {

                setChunks(data);
            }

        } catch (err: unknown) {

            if (requestId === chunkRequestId.current) {

                setChunkError(getErrorMessage(err));
            }

        } finally {

            if (requestId === chunkRequestId.current) {

                setLoadingChunks(false);
            }
        }
    }

    function closeChunks() {

        chunkRequestId.current++;

        setSelectedDocument(null);
        setChunks([]);
        setChunkError("");
        setLoadingChunks(false);
    }

    // Delete a document.

    async function handleDelete(
        document: KnowledgeDocument
    ) {

        if (uploading || deletingId || loading) {
            return;
        }

        const confirmed = window.confirm(
            `Delete "${document.title}"? Its knowledge chunks will also be removed.`
        );

        if (!confirmed) {
            return;
        }

        setDeletingId(document.id);
        setError("");
        setSuccess("");

        try {

            await deleteKnowledgeDocument(document.id);

            setSuccess("Document deleted successfully.");

            if (selectedDocument?.id === document.id) {
                closeChunks();
            }

        } catch (err: unknown) {

            setError(getErrorMessage(err));

        } finally {

            await loadDocuments();

            setDeletingId(null);
        }
    }

    const readyCount = documents.filter(
        (document) => document.status === "READY"
    ).length;

    const failedCount = documents.filter(
        (document) => document.status === "FAILED"
    ).length;

    const busy =
        uploading || deletingId !== null || loading;

    return (

        <main className="knowledge-page">

            {/* Page heading */}

            <header className="knowledge-header">

                <div className="knowledge-heading">

                    <div className="knowledge-heading-icon">
                        <Database size={28} />
                    </div>

                    <div>

                        <h1>Knowledge Management</h1>

                        <p>
                            Manage documents used by your
                            AI booking assistant.
                        </p>

                    </div>

                </div>

                <button
                    type="button"
                    className="knowledge-secondary-btn"
                    disabled={busy}
                    onClick={() => {
                        setError("");
                        void loadDocuments();
                    }}
                >

                    <RefreshCw
                        size={17}
                        className={
                            loading ? "knowledge-spin" : ""
                        }
                    />

                    Refresh

                </button>

            </header>

            {/* Statistics */}

            <section className="knowledge-stats">

                <article className="knowledge-stat">

                    <Database
                        size={24}
                        className="knowledge-purple"
                    />

                    <span>Total Documents</span>

                    <strong>{documents.length}</strong>

                </article>

                <article className="knowledge-stat">

                    <CheckCircle
                        size={24}
                        className="knowledge-green"
                    />

                    <span>Ready Documents</span>

                    <strong>{readyCount}</strong>

                </article>

                <article className="knowledge-stat">

                    <AlertCircle
                        size={24}
                        className="knowledge-red"
                    />

                    <span>Failed Documents</span>

                    <strong>{failedCount}</strong>

                </article>

            </section>

            {/* Notifications */}

            {error && (

                <div
                    className="knowledge-alert error"
                    role="alert"
                >

                    <AlertCircle size={20} />

                    <span>{error}</span>

                    <button
                        type="button"
                        aria-label="Dismiss error"
                        onClick={() => setError("")}
                    >
                        <X size={18} />
                    </button>

                </div>
            )}

            {success && (

                <div
                    className="knowledge-alert success"
                    role="status"
                >

                    <CheckCircle size={20} />

                    <span>{success}</span>

                    <button
                        type="button"
                        aria-label="Dismiss notification"
                        onClick={() => setSuccess("")}
                    >
                        <X size={18} />
                    </button>

                </div>
            )}

            {/* Upload section */}

            <section className="knowledge-card">

                <h2>Upload New Document</h2>

                <p className="knowledge-description">
                    Add salon policies, FAQs and price lists
                    to the AI knowledge base.
                </p>

                <form
                    className="knowledge-form"
                    onSubmit={handleUpload}
                >

                    <div className="knowledge-form-grid">

                        <div className="knowledge-field">

                            <label htmlFor="knowledge-title">
                                Document Title
                            </label>

                            <input
                                id="knowledge-title"
                                type="text"
                                placeholder="e.g. Salon FAQ"
                                value={title}
                                disabled={uploading}
                                required
                                maxLength={150}
                                onChange={(event) =>
                                    setTitle(event.target.value)
                                }
                            />

                        </div>

                        <div className="knowledge-field">

                            <label htmlFor="knowledge-type">
                                Document Type
                            </label>

                            <select
                                id="knowledge-type"
                                value={documentType}
                                disabled={uploading}
                                onChange={(event) =>
                                    setDocumentType(
                                        event.target.value as KnowledgeDocumentType
                                    )
                                }
                            >

                                {DOCUMENT_TYPES.map((type) => (

                                    <option
                                        key={type.value}
                                        value={type.value}
                                    >
                                        {type.label}
                                    </option>

                                ))}

                            </select>

                        </div>

                    </div>

                    <input
                        ref={fileInputRef}
                        type="file"
                        accept=".pdf,.docx,.txt"
                        hidden
                        disabled={uploading}
                        onChange={(event) =>
                            handleFileSelection(
                                event.target.files?.[0] || null
                            )
                        }
                    />

                    <button
                        type="button"
                        className="knowledge-upload-area"
                        disabled={uploading}
                        onClick={() =>
                            fileInputRef.current?.click()
                        }
                    >

                        {file ? (

                            <>

                                <FileText size={36} />

                                <strong>{file.name}</strong>

                                <span>
                                    {formatFileSize(file.size)}
                                </span>

                                <small>
                                    Click to choose another file
                                </small>

                            </>

                        ) : (

                            <>

                                <UploadCloud size={40} />

                                <strong>
                                    Click to choose a document
                                </strong>

                                <span>
                                    PDF, DOCX or TXT
                                </span>

                                <small>
                                    Maximum file size: 5 MB
                                </small>

                            </>
                        )}

                    </button>

                    {uploading && (

                        <div
                            className="knowledge-progress"
                            role="status"
                        >

                            <div className="knowledge-progress-label">

                                <span>
                                    {uploadProgress < 100
                                        ? "Uploading document..."
                                        : "Processing document and generating embeddings..."}
                                </span>

                                <strong>
                                    {uploadProgress}%
                                </strong>

                            </div>

                            <progress
                                value={uploadProgress}
                                max={100}
                            />

                            <small>
                                Please wait until processing finishes.
                            </small>

                        </div>
                    )}

                    <button
                        type="submit"
                        className="knowledge-primary-btn"
                        disabled={
                            busy ||
                            !file ||
                            !title.trim()
                        }
                    >

                        {uploading ? (

                            <>

                                <LoaderCircle
                                    size={19}
                                    className="knowledge-spin"
                                />

                                Processing...

                            </>

                        ) : (

                            <>

                                <UploadCloud size={19} />

                                Upload Document

                            </>
                        )}

                    </button>

                </form>

            </section>

            {/* Documents section */}

            <section className="knowledge-card">

                <h2>Uploaded Documents</h2>

                <p className="knowledge-description">
                    View and manage your existing knowledge base.
                </p>

                {loading ? (

                    <div className="knowledge-empty">

                        <LoaderCircle
                            size={32}
                            className="knowledge-spin"
                        />

                        <p>Loading documents...</p>

                    </div>

                ) : documents.length === 0 ? (

                    <div className="knowledge-empty">

                        <Database size={42} />

                        <h3>No documents available</h3>

                        <p>
                            Upload your first document
                            to get started.
                        </p>

                    </div>

                ) : (

                    <div className="knowledge-table-wrapper">

                        <table className="knowledge-table">

                            <thead>

                                <tr>

                                    <th>Document</th>
                                    <th>Type</th>
                                    <th>Status</th>
                                    <th>Chunks</th>
                                    <th>Actions</th>

                                </tr>

                            </thead>

                            <tbody>

                                {documents.map((document) => (

                                    <tr key={document.id}>

                                        <td>

                                            <div className="knowledge-document-info">

                                                <FileText size={23} />

                                                <div>

                                                    <strong>
                                                        {document.title}
                                                    </strong>

                                                    <small>
                                                        {document.fileName}
                                                    </small>

                                                    <small>
                                                        {formatFileSize(
                                                            document.fileSize
                                                        )}
                                                    </small>

                                                    {document.status === "FAILED" &&
                                                        document.errorMessage && (

                                                        <small className="knowledge-red">
                                                            {document.errorMessage}
                                                        </small>
                                                    )}

                                                </div>

                                            </div>

                                        </td>

                                        <td>

                                            {document.documentType.replaceAll(
                                                "_",
                                                " "
                                            )}

                                        </td>

                                        <td>

                                            <span
                                                className={
                                                    `knowledge-status ${document.status.toLowerCase()}`
                                                }
                                            >

                                                {document.status}

                                            </span>

                                        </td>

                                        <td>

                                            {document.chunkCount}

                                        </td>

                                        <td>

                                            <div className="knowledge-actions">

                                                <button
                                                    type="button"
                                                    title="View document chunks"
                                                    aria-label={`View ${document.title}`}
                                                    disabled={
                                                        document.status !== "READY" ||
                                                        busy
                                                    }
                                                    onClick={() =>
                                                        void handleViewChunks(document)
                                                    }
                                                >

                                                    <Eye size={18} />

                                                </button>

                                                <button
                                                    type="button"
                                                    title="Delete document"
                                                    aria-label={`Delete ${document.title}`}
                                                    className="knowledge-delete-btn"
                                                    disabled={
                                                        busy ||
                                                        document.status === "PROCESSING" ||
                                                        document.status === "DELETING"
                                                    }
                                                    onClick={() =>
                                                        void handleDelete(document)
                                                    }
                                                >

                                                    {deletingId === document.id ? (

                                                        <LoaderCircle
                                                            size={18}
                                                            className="knowledge-spin"
                                                        />

                                                    ) : (

                                                        <Trash2 size={18} />

                                                    )}

                                                </button>

                                            </div>

                                        </td>

                                    </tr>

                                ))}

                            </tbody>

                        </table>

                    </div>
                )}

            </section>

            {/* Document chunk viewer */}

            {selectedDocument && (

                <section
                    className="knowledge-card knowledge-chunk-panel"
                    aria-label="Document chunks"
                >

                    <div className="knowledge-chunk-heading">

                        <div>

                            <h2>{selectedDocument.title}</h2>

                            <p className="knowledge-description">
                                Extracted document chunks
                            </p>

                        </div>

                        <button
                            type="button"
                            className="knowledge-secondary-btn"
                            onClick={closeChunks}
                        >

                            <X size={20} />

                            Close

                        </button>

                    </div>

                    <div className="knowledge-document-meta">

                        <span>
                            File: {selectedDocument.fileName}
                        </span>

                        <span>
                            Chunks: {selectedDocument.chunkCount}
                        </span>

                    </div>

                    {loadingChunks ? (

                        <div className="knowledge-empty">

                            <LoaderCircle
                                size={32}
                                className="knowledge-spin"
                            />

                            <p>Loading chunks...</p>

                        </div>

                    ) : chunkError ? (

                        <div
                            className="knowledge-alert error"
                            role="alert"
                        >

                            {chunkError}

                        </div>

                    ) : chunks.length === 0 ? (

                        <div className="knowledge-empty">

                            No chunks available.

                        </div>

                    ) : (

                        <div className="knowledge-chunks">

                            {chunks.map((chunk) => (

                                <article
                                    key={chunk.id || chunk.chunkIndex}
                                    className="knowledge-chunk"
                                >

                                    <header>

                                        <strong>
                                            Chunk {chunk.chunkIndex + 1}
                                        </strong>

                                        {chunk.pageNumber != null && (

                                            <span>
                                                Page {chunk.pageNumber}
                                            </span>

                                        )}

                                    </header>

                                    <p>{chunk.content}</p>

                                </article>

                            ))}

                        </div>
                    )}

                </section>
            )}

        </main>
    );
}