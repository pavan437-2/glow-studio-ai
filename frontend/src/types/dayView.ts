export type DayViewAppointmentStatus =
    | "CONFIRMED"
    | "CANCELLED"
    | "COMPLETED"
    | "NO_SHOW";

export type DayViewBookingSource =
    | "ONLINE"
    | "AI_CHAT"
    | "WALK_IN";

export type DayViewSlotStatus =
    | "AVAILABLE"
    | "BOOKED"
    | "COMPLETED"
    | "NO_SHOW"
    | "BREAK"
    | "WEEKLY_OFF"
    | "HOLIDAY"
    | "OUTSIDE_WORKING_HOURS"
    | "PAST"
    | "INACTIVE"
    | "SCHEDULE_NOT_CONFIGURED"
    | "OUTSIDE_BOOKING_WINDOW";

export interface DayViewStats {

    totalAppointments: number;

    confirmedAppointments: number;

    completedAppointments: number;

    cancelledAppointments: number;

    otherAppointments: number;

    expectedRevenue: number;

    completedServiceValue: number;
}

export interface DayViewSlot {

    startTime: string;

    endTime: string;

    status: DayViewSlotStatus;

    appointmentId: string | null;

    reason: string | null;
}

export interface DayViewAppointment {

    appointmentId: string;

    customerName: string;

    customerPhone: string;

    customerEmail: string | null;

    serviceId: string;

    serviceName: string;

    stylistId: string;

    stylistName: string;

    durationMinutes: number;

    price: number;

    startTime: string;

    endTime: string;

    status: DayViewAppointmentStatus;

    source: DayViewBookingSource;

    notes: string | null;
}

export interface StylistDayView {

    stylistId: string;

    stylistName: string;

    working: boolean;

    unavailableReason: string | null;

    slots: DayViewSlot[];

    appointments: DayViewAppointment[];
}

export interface DayViewResponse {

    date: string;

    timeZone: string;

    slotDurationMinutes: number;

    salonClosed: boolean;

    closureReason: string | null;

    stats: DayViewStats;

    stylists: StylistDayView[];
}

export interface UpdateAppointmentStatusRequest {

    status: DayViewAppointmentStatus;
}

export interface WeekViewDayResponse {

    date: string;

    salonClosed: boolean;

    closureReason: string | null;

    totalAppointments: number;

    confirmedAppointments: number;

    completedAppointments: number;

    cancelledAppointments: number;

    noShowAppointments: number;

    appointments: DayViewAppointment[];
}


export interface WeekViewResponse {

    weekStart: string;

    weekEnd: string;

    timeZone: string;

    totalAppointments: number;

    confirmedAppointments: number;

    completedAppointments: number;

    cancelledAppointments: number;

    noShowAppointments: number;

    days: WeekViewDayResponse[];
}