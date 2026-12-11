export type ReminderStatus =
    | "DRAFT"
    | "SENT"
    | "DISCARDED";

export type ReminderLanguage =
    | "ENGLISH"
    | "HINDI"
    | "HINGLISH";

export type ReminderChannel =
    | "WHATSAPP"
    | "SMS"
    | "EMAIL"
    | "OTHER";


export interface ReminderAppointmentResponse {

    appointmentId: string;

    customerName: string;

    customerPhone: string | null;

    customerEmail: string | null;

    serviceName: string;

    stylistName: string;

    startTime: string;

    endTime: string;

    draftExists: boolean;

    reminderMarkedSent: boolean;
}


export interface GenerateReminderRequest {

    appointmentId: string;

    language: ReminderLanguage;

    channel: ReminderChannel;
}


export interface UpdateReminderRequest {

    message: string;
}


export interface MarkReminderSentRequest {

    channel: ReminderChannel;

    sentManually: boolean;
}


export interface ReminderLogResponse {

    id: string;

    appointmentId: string;

    customerName: string;

    serviceName: string;

    stylistName: string;

    appointmentStartTime: string;

    message: string;

    language: ReminderLanguage;

    channel: ReminderChannel;

    status: ReminderStatus;

    aiGenerated: boolean;

    manuallyEdited: boolean;

    createdBy: string;

    sentBy: string | null;

    createdAt: string;

    updatedAt: string;

    sentAt: string | null;
}


export interface ReminderStatsResponse {

    upcomingAppointments: number;

    totalDrafts: number;

    totalSent: number;

    totalDiscarded: number;
}