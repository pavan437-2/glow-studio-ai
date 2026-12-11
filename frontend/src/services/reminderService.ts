import api from "./api";

import type {

    ReminderAppointmentResponse,

    ReminderStatsResponse,

    ReminderLogResponse,

    ReminderStatus,

    GenerateReminderRequest,

    UpdateReminderRequest,

    MarkReminderSentRequest

} from "../types/reminder";


// Retrieve upcoming appointments.

export async function getUpcomingReminderAppointments(

    days = 2,

    signal?: AbortSignal

): Promise<ReminderAppointmentResponse[]> {

    const response =
        await api.get<ReminderAppointmentResponse[]>(

            "/admin/reminders/upcoming",

            {
                params: { days },

                signal
            }
        );

    return response.data;
}


// Retrieve reminder statistics.

export async function getReminderStats(

    days = 2,

    signal?: AbortSignal

): Promise<ReminderStatsResponse> {

    const response =
        await api.get<ReminderStatsResponse>(

            "/admin/reminders/stats",

            {
                params: { days },

                signal
            }
        );

    return response.data;
}


// Retrieve reminder history.

export async function getReminders(

    status?: ReminderStatus,

    appointmentId?: string,

    signal?: AbortSignal

): Promise<ReminderLogResponse[]> {

    const response =
        await api.get<ReminderLogResponse[]>(

            "/admin/reminders",

            {
                params: {
                    status,
                    appointmentId
                },

                signal
            }
        );

    return response.data;
}


// Retrieve a single reminder.

export async function getReminder(

    reminderId: string

): Promise<ReminderLogResponse> {

    const response =
        await api.get<ReminderLogResponse>(

            `/admin/reminders/${reminderId}`
        );

    return response.data;
}


// Generate reminder.

export async function generateReminder(

    request: GenerateReminderRequest

): Promise<ReminderLogResponse> {

    const response =
        await api.post<ReminderLogResponse>(

            "/admin/reminders/generate",

            request,

            {
                timeout: 90000
            }
        );

    return response.data;
}


// Update reminder message.

export async function updateReminderMessage(

    reminderId: string,

    request: UpdateReminderRequest

): Promise<ReminderLogResponse> {

    const response =
        await api.patch<ReminderLogResponse>(

            `/admin/reminders/${reminderId}/message`,

            request
        );

    return response.data;
}


// Mark reminder as manually sent.

export async function markReminderSent(

    reminderId: string,

    request: MarkReminderSentRequest

): Promise<ReminderLogResponse> {

    const response =
        await api.patch<ReminderLogResponse>(

            `/admin/reminders/${reminderId}/mark-sent`,

            request
        );

    return response.data;
}


// Discard reminder draft.

export async function discardReminder(

    reminderId: string

): Promise<ReminderLogResponse> {

    const response =
        await api.patch<ReminderLogResponse>(

            `/admin/reminders/${reminderId}/discard`
        );

    return response.data;
}