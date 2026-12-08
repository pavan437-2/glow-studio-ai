export type DayOfWeek =
    | "MONDAY"
    | "TUESDAY"
    | "WEDNESDAY"
    | "THURSDAY"
    | "FRIDAY"
    | "SATURDAY"
    | "SUNDAY";

export interface BreakPeriod {
    startTime: string;
    endTime: string;
}

export interface WorkingDay {
    dayOfWeek: DayOfWeek;
    working: boolean;
    startTime: string | null;
    endTime: string | null;
    breaks: BreakPeriod[];
}

export interface ScheduleRequest {
    weeklySchedule: WorkingDay[];
}