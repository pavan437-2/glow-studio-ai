import api from "./api";

import type {
    Stylist,
    StylistRequest,
} from "../types/stylist";

// Get all stylists
export async function getStylists(): Promise<Stylist[]> {
    const response = await api.get<Stylist[]>("/stylists");

    return response.data;
}

// Get active stylists
export async function getActiveStylists(): Promise<Stylist[]> {
    const response = await api.get<Stylist[]>(
        "/stylists/active"
    );

    return response.data;
}

// Get stylist by ID
export async function getStylistById(
    id: string
): Promise<Stylist> {
    const response = await api.get<Stylist>(
        `/stylists/${id}`
    );

    return response.data;
}

// Create stylist
export async function createStylist(
    stylist: StylistRequest
): Promise<Stylist> {
    const response = await api.post<Stylist>(
        "/stylists",
        stylist
    );

    return response.data;
}

// Update stylist
export async function updateStylist(
    id: string,
    stylist: StylistRequest
): Promise<Stylist> {
    const response = await api.put<Stylist>(
        `/stylists/${id}`,
        stylist
    );

    return response.data;
}

// Deactivate stylist
export async function deleteStylist(
    id: string
): Promise<void> {
    await api.delete(`/stylists/${id}`);
}

// Get eligible stylists
export async function getEligibleStylists(
    serviceId: string
): Promise<Stylist[]> {
    const response = await api.get<Stylist[]>(
        "/stylists/eligible",
        {
            params: { serviceId },
        }
    );

    return response.data;
}