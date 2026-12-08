import api from "./api";

import type {
    Stylist,
    StylistRequest
} from "../types/stylist";


// Get all stylists
export async function getStylists(): Promise<Stylist[]> {

    const response = await api.get<Stylist[]>(
        "/stylists"
    );

    return response.data;
}


// Get only active stylists
export async function getActiveStylists(): Promise<Stylist[]> {

    const stylists = await getStylists();

    return stylists.filter(
        (stylist) => stylist.active
    );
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


// Create a new stylist
export async function createStylist(
    request: StylistRequest
): Promise<Stylist> {

    const response = await api.post<Stylist>(
        "/stylists",
        request
    );

    return response.data;
}


// Update an existing stylist
export async function updateStylist(
    id: string,
    request: StylistRequest
): Promise<Stylist> {

    const response = await api.put<Stylist>(
        `/stylists/${id}`,
        request
    );

    return response.data;
}


// Deactivate a stylist
export async function deleteStylist(
    id: string
): Promise<void> {

    await api.delete(
        `/stylists/${id}`
    );
}


// Get stylists eligible for a selected service
export async function getEligibleStylists(
    serviceId: string,
    signal?: AbortSignal
): Promise<Stylist[]> {

    const response = await api.get<Stylist[]>(
        "/stylists/eligible",
        {
            params: {
                serviceId
            },
            signal
        }
    );

    return response.data;
}