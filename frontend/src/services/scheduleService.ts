import api from "./api";

import type {
    WorkingDay,
    ScheduleRequest,
} from "../types/schedule";

export async function getSchedule(
    stylistId: string
): Promise<WorkingDay[]> {

    const response = await api.get<WorkingDay[]>(
        `/stylists/${stylistId}/schedule`
    );

    return response.data;
}

export async function updateSchedule(
    stylistId: string,
    request: ScheduleRequest
): Promise<WorkingDay[]> {

    const response = await api.put<WorkingDay[]>(
        `/stylists/${stylistId}/schedule`,
        request
    );

    return response.data;
}