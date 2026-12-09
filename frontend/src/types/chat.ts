import type {
  BookingResponse,
  AppointmentDetailsResponse,
} from "./appointment";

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

export interface ChatMessage {
  id: string;
  role: ChatRole;
  content: string;
  timestamp: string;
}

export interface ChatRequest {
  sessionId?: string;
  message: string;
}

export interface PendingActionResponse {
  actionId: string;
  type: PendingActionType;
  status: PendingActionStatus;
  summary: string;
  expiresAt: string;
}

export interface ChatResponse {
  sessionId: string;
  reply: string;
  executedTools: string[];
  expiresAt: string;
  pendingAction: PendingActionResponse | null;
}

export interface ConfirmActionRequest {
  sessionId: string;
  actionId: string;
}

export interface ConfirmActionResponse {
  actionId: string;
  status: PendingActionStatus;
  message: string;
  booking: BookingResponse | null;
  appointment: AppointmentDetailsResponse | null;
}

export interface VerifyChatAppointmentRequest {
  sessionId: string;
  appointmentId: string;
  managementToken: string;
}

export interface VerifiedAppointmentResponse {
  verified: boolean;
  appointment: AppointmentDetailsResponse;
  expiresAt: string;
  message: string;
}

export interface BookingCredentialResponse {
  appointmentId: string;
  managementToken: string;
  message: string;
}

export interface AppointmentCredentials {
  appointmentId: string;
  managementToken: string;
}