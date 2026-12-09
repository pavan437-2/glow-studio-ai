import api from "./api";

import type {
  ChatRequest,
  ChatResponse,
  ConfirmActionRequest,
  ConfirmActionResponse,
  VerifyChatAppointmentRequest,
  VerifiedAppointmentResponse,
  BookingCredentialResponse,
} from "../types/chat";

// Send a message to the AI assistant.

export async function sendChatMessage(
  request: ChatRequest,
): Promise<ChatResponse> {
  const response = await api.post<ChatResponse>(
    "/chat/message",
    request,
    {
      timeout: 180000,
    },
  );

  return response.data;
}

// Confirm a prepared appointment action.

export async function confirmChatAction(
  request: ConfirmActionRequest,
): Promise<ConfirmActionResponse> {
  const response = await api.post<ConfirmActionResponse>(
    "/chat/confirm",
    request,
    {
      timeout: 60000,
    },
  );

  return response.data;
}

// Reject a prepared appointment action.

export async function rejectChatAction(
  request: ConfirmActionRequest,
): Promise<ConfirmActionResponse> {
  const response = await api.post<ConfirmActionResponse>(
    "/chat/reject",
    request,
    {
      timeout: 60000,
    },
  );

  return response.data;
}

// Check the actual outcome of an action.

export async function getChatActionStatus(
  request: ConfirmActionRequest,
): Promise<ConfirmActionResponse> {
  const response = await api.post<ConfirmActionResponse>(
    "/chat/action-status",
    request,
    {
      timeout: 60000,
    },
  );

  return response.data;
}

// Securely verify an existing appointment.

export async function verifyChatAppointment(
  request: VerifyChatAppointmentRequest,
): Promise<VerifiedAppointmentResponse> {
  const response =
    await api.post<VerifiedAppointmentResponse>(
      "/chat/verify-appointment",
      request,
      {
        timeout: 60000,
      },
    );

  return response.data;
}

// Recover and rotate appointment credentials.

export async function recoverChatCredentials(
  request: ConfirmActionRequest,
): Promise<BookingCredentialResponse> {
  const response = await api.post<BookingCredentialResponse>(
    "/chat/recover-credentials",
    request,
    {
      timeout: 60000,
    },
  );

  return response.data;
}