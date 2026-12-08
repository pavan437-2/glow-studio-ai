import api from "./api";

import type {
    AvailabilityResponse
} from "../types/availability";

export async function getAvailability(
    serviceId: string,
    stylistId: string,
    date: string,
    signal?: AbortSignal
): Promise<AvailabilityResponse> {

    const response =
        await api.get<AvailabilityResponse>(
            "/availability",
            {
                params: {
                    serviceId,
                    stylistId,
                    date
                },
                signal
            }
        );

    return response.data;
} 