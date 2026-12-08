import api from "./api";

import type {
    Holiday,
    HolidayRequest,
} from "../types/holiday";

export async function getHolidays(): Promise<Holiday[]> {

    const response = await api.get<Holiday[]>(
        "/holidays"
    );

    return response.data;
}

export async function createHoliday(
    request: HolidayRequest
): Promise<Holiday> {

    const response = await api.post<Holiday>(
        "/holidays",
        request
    );

    return response.data;
}

export async function deleteHoliday(
    id: string
): Promise<void> {

    await api.delete(`/holidays/${id}`);
}