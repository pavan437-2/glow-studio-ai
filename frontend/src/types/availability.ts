export interface AvailableSlot {
    startTime: string;
    endTime: string;
    localStartTime: string;
    localEndTime: string;
}

export interface AvailabilityResponse {
    serviceId: string;
    serviceName: string;
    stylistId: string;
    stylistName: string;
    date: string;
    timezone: string;
    durationMinutes: number;
    price: number;
    message: string;
    slots: AvailableSlot[];
}