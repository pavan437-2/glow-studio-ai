import type { WorkingDay } from "./schedule";

export interface Stylist {
    id: string;
    name: string;
    email: string;
    phone: string;
    serviceIds: string[];
    active: boolean;
    weeklySchedule?: WorkingDay[];
}

export interface StylistRequest {
    name: string;
    email: string;
    phone: string;
    serviceIds: string[];
    active: boolean;
}