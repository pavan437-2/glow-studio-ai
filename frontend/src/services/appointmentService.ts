import api from "./api";

import type {
    BookingRequest,
    BookingResponse
} from "../types/appointment";

export async function createAppointment(
    request: BookingRequest
): Promise<BookingResponse> {

    const response =
        await api.post<BookingResponse>(
            "/appointments",
            request
        );

    return response.data;
}