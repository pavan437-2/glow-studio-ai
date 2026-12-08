export const SALON_TIMEZONE = "Asia/Kolkata";

export function getSalonDate(
    daysAhead = 0
): string {

    const parts = new Intl.DateTimeFormat(
        "en-GB",
        {
            timeZone: SALON_TIMEZONE,
            year: "numeric",
            month: "2-digit",
            day: "2-digit"
        }
    ).formatToParts(new Date());

    const year = Number(
        parts.find(p => p.type === "year")?.value
    );

    const month = Number(
        parts.find(p => p.type === "month")?.value
    );

    const day = Number(
        parts.find(p => p.type === "day")?.value
    );

    const date = new Date(
        Date.UTC(year, month - 1, day + daysAhead)
    );

    return date.toISOString().slice(0, 10);
}

export function formatAppointmentDate(
    timestamp: string
): string {

    return new Intl.DateTimeFormat(
        "en-IN",
        {
            timeZone: SALON_TIMEZONE,
            day: "numeric",
            month: "long",
            year: "numeric",
            weekday: "long"
        }
    ).format(new Date(timestamp));
}

export function formatAppointmentTime(
    timestamp: string
): string {

    return new Intl.DateTimeFormat(
        "en-IN",
        {
            timeZone: SALON_TIMEZONE,
            hour: "numeric",
            minute: "2-digit",
            hour12: true
        }
    ).format(new Date(timestamp));
}

export function formatPrice(
    price: number
): string {

    return new Intl.NumberFormat(
        "en-IN",
        {
            style: "currency",
            currency: "INR",
            maximumFractionDigits: 2
        }
    ).format(price);
}