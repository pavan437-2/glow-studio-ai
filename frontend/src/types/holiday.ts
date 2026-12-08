export interface Holiday {
    id: string;
    date: string;
    reason: string;
    stylistId: string | null;
}

export interface HolidayRequest {
    date: string;
    reason: string;
    stylistId: string | null;
}