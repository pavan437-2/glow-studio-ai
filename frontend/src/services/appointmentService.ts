import api from "./api";

import type {
    BookingRequest,
    BookingResponse,
    ManageBookingRequest,
    RescheduleAvailabilityRequest,
    RescheduleRequest,
    AppointmentDetailsResponse,
} from "../types/appointment";

import type { AvailableSlot } from "../types/availability";

// Create a new appointment

export async function createAppointment(
    request: BookingRequest
): Promise<BookingResponse> {

    const response = await api.post<BookingResponse>(
        "/appointments",
        request
    );

    return response.data;
}

// Retrieve an existing appointment

export async function lookupAppointment(
    appointmentId: string,
    request: ManageBookingRequest
): Promise<AppointmentDetailsResponse> {

    const response = await api.post<AppointmentDetailsResponse>(
        `/appointments/${encodeURIComponent(appointmentId)}/lookup`,
        request
    );

    return response.data;
}

// Retrieve available rescheduling slots

export async function getRescheduleAvailability(
    appointmentId: string,
    request: RescheduleAvailabilityRequest,
    signal?: AbortSignal
): Promise<AvailableSlot[]> {

    const response = await api.post<AvailableSlot[]>(
        `/appointments/${encodeURIComponent(appointmentId)}/availability`,
        request,
        { signal }
    );

    return response.data;
}

// Cancel an appointment

export async function cancelAppointment(
    appointmentId: string,
    request: ManageBookingRequest
): Promise<AppointmentDetailsResponse> {

    const response = await api.post<AppointmentDetailsResponse>(
        `/appointments/${encodeURIComponent(appointmentId)}/cancel`,
        request
    );

    return response.data;
}

// Reschedule an appointment

export async function rescheduleAppointment(
    appointmentId: string,
    request: RescheduleRequest
): Promise<AppointmentDetailsResponse> {

    const response = await api.post<AppointmentDetailsResponse>(
        `/appointments/${encodeURIComponent(appointmentId)}/reschedule`,
        request
    );

    return response.data;
}