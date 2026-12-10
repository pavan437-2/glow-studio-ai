import api from "./api";

import type {
    CreateHandoverRequest,
    CustomerHandoverResponse,
    HandoverResponse,
    HandoverStatus,
    HandoverStatsResponse,
    UpdateHandoverStatusRequest,
} from "../types/handover";

// Create a customer support request.

export async function createHandover(
    request: CreateHandoverRequest,
): Promise<CustomerHandoverResponse> {

    const response =
        await api.post<CustomerHandoverResponse>(
            "/handover",
            request,
            {
                timeout: 60000,
            },
        );

    return response.data;
}

// Retrieve all support requests.

export async function getHandovers(
    status?: HandoverStatus,
): Promise<HandoverResponse[]> {

    const response =
        await api.get<HandoverResponse[]>(
            "/admin/handovers",
            {
                params: status
                    ? { status }
                    : undefined,
            },
        );

    return response.data;
}

// Retrieve individual support request.

export async function getHandover(
    requestId: string,
): Promise<HandoverResponse> {

    const response =
        await api.get<HandoverResponse>(
            `/admin/handovers/${encodeURIComponent(requestId)}`,
        );

    return response.data;
}

// Update support request status.

export async function updateHandoverStatus(
    requestId: string,
    request: UpdateHandoverStatusRequest,
): Promise<HandoverResponse> {

    const response =
        await api.patch<HandoverResponse>(
            `/admin/handovers/${encodeURIComponent(requestId)}/status`,
            request,
        );

    return response.data;
}

// Retrieve dashboard statistics.

export async function getHandoverStats():
    Promise<HandoverStatsResponse> {

    const response =
        await api.get<HandoverStatsResponse>(
            "/admin/handovers/stats",
        );

    return response.data;
}