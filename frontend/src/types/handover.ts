export type HandoverStatus =
    | "OPEN"
    | "IN_PROGRESS"
    | "RESOLVED";

// Reason returned by the backend HandoverReason enum.

export type HandoverReason = string;

// Suggestion returned by Gemini chat API.

export interface HandoverSuggestion {
    reason: HandoverReason;
    summary: string;
}

// Customer support request.

export interface CreateHandoverRequest {
    sessionId: string;
    customerName: string;
    customerPhone: string;
    customerEmail?: string;
    reason: HandoverReason;
    summary: string;
    consent: boolean;
}

// Customer support response.

export interface CustomerHandoverResponse {
    requestId: string;
    status: HandoverStatus;
    alreadyExists: boolean;
    message: string;
    createdAt: string;
}

// Admin support request details.

export interface HandoverResponse {
    id: string;
    customerName: string;
    customerPhone: string;
    customerEmail: string | null;
    reason: HandoverReason;
    summary: string;
    status: HandoverStatus;
    assignedTo: string | null;
    staffNotes: string | null;
    createdAt: string;
    updatedAt: string;
    resolvedAt: string | null;
}

// Admin status update request.

export interface UpdateHandoverStatusRequest {
    status: HandoverStatus;
    assignedTo?: string;
    staffNotes?: string;
}

// Admin dashboard statistics.

export interface HandoverStatsResponse {
    total: number;
    open: number;
    inProgress: number;
    resolved: number;
}