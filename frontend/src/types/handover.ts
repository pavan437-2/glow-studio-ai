export type HandoverStatus =
    | "OPEN"
    | "IN_PROGRESS"
    | "RESOLVED";

export type HandoverReason =
    | "CUSTOMER_REQUEST"
    | "INSUFFICIENT_KNOWLEDGE"
    | "SPECIAL_SERVICE_REQUEST"
    | "PAYMENT_ISSUE"
    | "COMPLAINT"
    | "APPOINTMENT_ISSUE"
    | "OTHER";

export interface HandoverSuggestion {
    reason: HandoverReason;
    summary: string;
}

export interface CreateHandoverRequest {
    sessionId: string;
    customerName: string;
    customerPhone: string;
    customerEmail?: string;
    reason: HandoverReason;
    summary: string;
    consent: boolean;
}

export interface CustomerHandoverResponse {
    requestId: string;
    status: HandoverStatus;
    alreadyExists: boolean;
    message: string;
    createdAt: string;
}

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

export interface UpdateHandoverStatusRequest {
    status: HandoverStatus;
    assignedTo?: string;
    staffNotes?: string;
}

export interface HandoverStatsResponse {
    total: number;
    open: number;
    inProgress: number;
    resolved: number;
}