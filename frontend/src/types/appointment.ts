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

// Create appointment request

export interface BookingRequest {
    customerName: string;
    customerPhone: string;
    customerEmail?: string;
    serviceId: string;
    stylistId: string;
    startTime: string;
    notes?: string;
}

// Create appointment response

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

// Booking conflict response

export interface BookingConflictResponse {
    code: string;
    message: string;
    serviceId: string;
    stylistId: string;
    date: string;
    availableSlots: AvailableSlot[];
}

// NEW: Retrieve or cancel appointment request

export interface ManageBookingRequest {
    managementToken: string;
}

// NEW: Rescheduling availability request

export interface RescheduleAvailabilityRequest {
    managementToken: string;
    date: string;
}

// NEW: Reschedule appointment request

export interface RescheduleRequest {
    managementToken: string;
    startTime: string;
}

// NEW: Appointment details response

export interface AppointmentDetailsResponse {
    appointmentId: string;
    customerName: string;
    serviceId: string;
    serviceName: string;
    stylistId: string;
    stylistName: string;
    startTime: string;
    endTime: string;
    durationMinutes: number;
    price: number;
    status: AppointmentStatus;
    source: BookingSource;
    message: string;
}