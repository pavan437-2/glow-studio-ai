import api from "./api";

import type {
    SalonService,
    ServiceRequest,
} from "../types/service";

// Get all services
export async function getServices(): Promise<SalonService[]> {
    const response = await api.get<SalonService[]>("/services");
    return response.data;
}

// Get active services
export async function getActiveServices(): Promise<SalonService[]> {
    const response = await api.get<SalonService[]>("/services/active");
    return response.data;
}

// Get a service by ID
export async function getServiceById(
    id: string
): Promise<SalonService> {
    const response = await api.get<SalonService>(
        `/services/${id}`
    );

    return response.data;
}

// Create service
export async function createService(
    service: ServiceRequest
): Promise<SalonService> {
    const response = await api.post<SalonService>(
        "/services",
        service
    );

    return response.data;
}

// Update service
export async function updateService(
    id: string,
    service: ServiceRequest
): Promise<SalonService> {
    const response = await api.put<SalonService>(
        `/services/${id}`,
        service
    );

    return response.data;
}

// Deactivate service
export async function deleteService(
    id: string
): Promise<void> {
    await api.delete(`/services/${id}`);
}