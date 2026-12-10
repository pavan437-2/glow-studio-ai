import api from "./api";

import type {
    DayViewResponse,
    DayViewAppointment,
    UpdateAppointmentStatusRequest,
} from "../types/dayView";

import type {
    BookingRequest,
    BookingResponse,
} from "../types/appointment";

import type {
    WeekViewResponse,
} from "../types/dayView";

const BASE_URL = "/admin/appointments";

// Retrieve daily appointment schedule.

export async function getDayView(
    date: string,
    stylistId?: string
): Promise<DayViewResponse> {

    const response = await api.get<DayViewResponse>(
        `${BASE_URL}/day-view`,
        {
            params: {
                date,
                ...(stylistId ? { stylistId } : {}),
            },
            timeout: 60000,
        }
    );

    return response.data;
}

// Retrieve appointment details.

export async function getDayViewAppointment(
    appointmentId: string
): Promise<DayViewAppointment> {

    const response = await api.get<DayViewAppointment>(
        `${BASE_URL}/${encodeURIComponent(appointmentId)}`,
        {
            timeout: 60000,
        }
    );

    return response.data;
}

// Update appointment status.

export async function updateAppointmentStatus(
    appointmentId: string,
    request: UpdateAppointmentStatusRequest
): Promise<DayViewAppointment> {

    const response = await api.patch<DayViewAppointment>(
        `${BASE_URL}/${encodeURIComponent(appointmentId)}/status`,
        request,
        {
            timeout: 60000,
        }
    );

    return response.data;
}

// Create a walk-in appointment.

export async function createWalkInAppointment(
    request: BookingRequest
): Promise<BookingResponse> {

    const response = await api.post<BookingResponse>(
        `${BASE_URL}/walk-in`,
        request,
        {
            timeout: 60000,
        }
    );

    return response.data;
}
export async function getWeekView(

    date: string,

    stylistId?: string,

    signal?: AbortSignal

): Promise<WeekViewResponse> {

    const response = await api.get<WeekViewResponse>(

        "/admin/appointments/week-view",

        {
            params: {

                date,

                stylistId: stylistId || undefined,
            },

            signal,
        }
    );

    return response.data;
}