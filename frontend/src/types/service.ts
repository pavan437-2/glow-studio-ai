export interface SalonService {
    id: string;
    name: string;
    description: string | null;
    durationMinutes: number;
    price: number;
    active: boolean;
}

export interface ServiceRequest {
    name: string;
    description: string;
    durationMinutes: number;
    price: number;
    active: boolean;
}