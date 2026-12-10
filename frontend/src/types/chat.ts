import type {
    BookingResponse,
    AppointmentDetailsResponse,
} from "./appointment";

import type {
    KnowledgeCitation,
} from "./knowledge";

import type {
    HandoverSuggestion,
} from "./handover";
export type ChatRole = "user" | "assistant";

export type PendingActionType =
    | "CREATE_BOOKING"
    | "CANCEL_BOOKING"
    | "RESCHEDULE_BOOKING";

export type PendingActionStatus =
    | "PENDING"
    | "PROCESSING"
    | "CONFIRMED"
    | "REJECTED"
    | "EXPIRED"
    | "FAILED"
    | "UNKNOWN";

// Individual Chat Message

export interface ChatMessage {
    id: string;
    role: ChatRole;
    content: string;
    timestamp: string;
    citations?: KnowledgeCitation[] | null;
}

// Chat Request

export interface ChatRequest {
    sessionId?: string;
    message: string;
}

// Pending Action

export interface PendingActionResponse {
    actionId: string;
    type: PendingActionType;
    status: PendingActionStatus;
    summary: string;
    expiresAt: string;
}

// Chat Response

export interface ChatResponse {

    sessionId: string;

    reply: string;

    executedTools: string[];

    expiresAt: string;

    pendingAction: PendingActionResponse | null;

    citations?: KnowledgeCitation[] | null;

    handoverSuggestion?: HandoverSuggestion | null;
}

// Confirm Action Request

export interface ConfirmActionRequest {
    sessionId: string;
    actionId: string;
}

// Confirm Action Response

export interface ConfirmActionResponse {
    actionId: string;
    status: PendingActionStatus;
    message: string;
    booking: BookingResponse | null;
    appointment: AppointmentDetailsResponse | null;
}

// Verify Existing Appointment Request

export interface VerifyChatAppointmentRequest {
    sessionId: string;
    appointmentId: string;
    managementToken: string;
}

// Verified Appointment Response

export interface VerifiedAppointmentResponse {
    verified: boolean;
    appointment: AppointmentDetailsResponse;
    expiresAt: string;
    message: string;
}

// Booking Credential Response

export interface BookingCredentialResponse {
    appointmentId: string;
    managementToken: string;
    message: string;
}

// Appointment Credentials

export interface AppointmentCredentials {
    appointmentId: string;
    managementToken: string;
}