export interface Stylist {
    id: string;
    name: string;
    email: string;
    phone: string;
    serviceIds: string[];
    active: boolean;
}

export interface StylistRequest {
    name: string;
    email: string;
    phone: string;
    serviceIds: string[];
    active: boolean;
}