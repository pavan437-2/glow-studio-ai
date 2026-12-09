import type { AvailableSlot } from "./availability";

export type AppointmentStatus =
    | "CONFIRMED"
    | "CANCELLED"
    | "COMPLETED"
    | "NO_SHOW";

export type BookingSource =
    | "ONLINE"
    | "AI_CHAT"
    | "WALK_IN";

export interface BookingRequest {
    customerName: string;
    customerPhone: string;
    customerEmail?: string;
    serviceId: string;
    stylistId: string;
    startTime: string;
    notes?: string;
}

export interface BookingResponse {
    appointmentId: string;
    customerName: string;
    serviceName: string;
    stylistName: string;
    startTime: string;
    endTime: string;
    durationMinutes: number;
    price: number;
    status: AppointmentStatus;
    source: BookingSource;
    message: string;
    managementToken: string;
}

export interface BookingConflictResponse {
    code: string;
    message: string;
    serviceId: string;
    stylistId: string;
    date: string;
    availableSlots: AvailableSlot[];
}