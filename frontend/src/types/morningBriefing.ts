export interface StylistBriefingResponse {

    stylistId: string;

    stylistName: string;

    workingToday: boolean;

    availabilityStatus: string;

    totalAppointments: number;

    confirmedAppointments: number;

    completedAppointments: number;

    bookedMinutes: number;

    availableMinutes: number;
}


export interface MorningBriefingStats {

    date: string;

    timeZone: string;

    salonClosed: boolean;

    closureReason: string | null;

    totalAppointments: number;

    confirmedAppointments: number;

    completedAppointments: number;

    cancelledAppointments: number;

    noShowAppointments: number;

    expectedRevenue: number;

    totalStylists: number;

    workingStylists: number;

    unavailableStylists: number;

    busiestStylist: string | null;

    availableSlotUnits: number;

    openHandovers: number;

    inProgressHandovers: number;

    pendingHandovers: number;

    stylists: StylistBriefingResponse[];
}


export interface MorningBriefingResponse {

    stats: MorningBriefingStats;

    summary: string;

    aiGenerated: boolean;

    message: string;

    generatedAt: string;
}