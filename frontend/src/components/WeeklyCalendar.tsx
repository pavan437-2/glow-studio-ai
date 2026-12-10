
import {
    useEffect,
    useState,
} from "react";

import {
    CalendarDays,
    ChevronLeft,
    ChevronRight,
    RefreshCw,
    LoaderCircle,
    AlertCircle,
    CalendarCheck,
    CalendarX,
    Clock,
    CheckCircle2,
    Users,
    X,
} from "lucide-react";

import { getWeekView } from "../services/dayViewService";

import type {
    WeekViewResponse,
    WeekViewDayResponse,
} from "../types/dayView";

import {
    getSalonDate,
    formatAppointmentTime,
    formatPrice,
} from "../utils/dateTime";

import "./WeeklyCalendar.css";


interface WeeklyCalendarProps {

    date: string;

    stylistId?: string;

    onDateChange: (date: string) => void;

    onOpenDay: (date: string) => void;
}


type WeekAppointment =
    WeekViewDayResponse["appointments"][number];


// Change calendar date without browser timezone issues.

function addDays(
    date: string,
    days: number
): string {

    const value = new Date(
        `${date}T12:00:00Z`
    );

    value.setUTCDate(
        value.getUTCDate() + days
    );

    return value.toISOString().slice(0, 10);
}


// Format calendar date.

function formatCalendarDate(
    date: string
): string {

    return new Intl.DateTimeFormat(

        "en-IN",

        {
            day: "numeric",
            month: "short",
            year: "numeric",
            timeZone: "UTC",
        }

    ).format(
        new Date(`${date}T12:00:00Z`)
    );
}


// Format weekday name.

function formatWeekday(
    date: string
): string {

    return new Intl.DateTimeFormat(

        "en-IN",

        {
            weekday: "short",
            timeZone: "UTC",
        }

    ).format(
        new Date(`${date}T12:00:00Z`)
    );
}


// Format appointment status.

function formatStatus(
    status: string
): string {

    switch (status) {

        case "CONFIRMED":
            return "Confirmed";

        case "COMPLETED":
            return "Completed";

        case "CANCELLED":
            return "Cancelled";

        case "NO_SHOW":
            return "No-show";

        default:
            return status;
    }
}


// Main Weekly Calendar Component.

export default function WeeklyCalendar({

    date,

    stylistId,

    onDateChange,

    onOpenDay,

}: WeeklyCalendarProps) {

    const [data, setData] =
        useState<WeekViewResponse | null>(null);

    const [loading, setLoading] =
        useState(true);

    const [error, setError] =
        useState("");

    const [refreshVersion, setRefreshVersion] =
        useState(0);

    const [selectedAppointment, setSelectedAppointment] =
        useState<WeekAppointment | null>(null);

    const [showCancelled, setShowCancelled] =
        useState(false);


    // Load weekly appointment data.

    useEffect(() => {

        const controller =
            new AbortController();

        async function loadWeek() {

            setLoading(true);

            setError("");

            setData(null);

            setSelectedAppointment(null);

            try {

                const response =
                    await getWeekView(

                        date,

                        stylistId,

                        controller.signal
                    );

                if (!controller.signal.aborted) {

                    setData(response);
                }

            } catch {

                if (!controller.signal.aborted) {

                    setError(

                        "Unable to load weekly appointments. Please try again."
                    );
                }

            } finally {

                if (!controller.signal.aborted) {

                    setLoading(false);
                }
            }
        }

        void loadWeek();

        return () => {

            controller.abort();
        };

    }, [
        date,
        stylistId,
        refreshVersion,
    ]);


    // Refresh current week.

    function refreshWeek() {

        setRefreshVersion(
            previous => previous + 1
        );
    }


    // Navigate to previous week.

    function previousWeek() {

        onDateChange(
            addDays(date, -7)
        );
    }


    // Navigate to next week.

    function nextWeek() {

        onDateChange(
            addDays(date, 7)
        );
    }


    // Navigate to current week.

    function currentWeek() {

        onDateChange(
            getSalonDate()
        );
    }


    // Open appointment details.

    function openAppointment(
        appointment: WeekAppointment
    ) {

        setSelectedAppointment(appointment);
    }


    return (

        <section className="wc-container">

            {/* Calendar Heading */}

            <div className="wc-heading">

                <div className="wc-heading-title">

                    <CalendarDays size={26} />

                    <div>

                        <h2>Weekly Calendar</h2>

                        <p>
                            View and manage appointments
                            across the entire week.
                        </p>

                    </div>

                </div>

                <button

                    type="button"

                    className="wc-button"

                    disabled={loading}

                    onClick={refreshWeek}

                >

                    <RefreshCw

                        size={17}

                        className={
                            loading ? "wc-spin" : ""
                        }

                    />

                    Refresh

                </button>

            </div>


            {/* Week Navigation */}

            <div className="wc-navigation">

                <div className="wc-navigation-buttons">

                    <button

                        type="button"

                        className="wc-icon-button"

                        aria-label="Previous week"

                        onClick={previousWeek}

                    >

                        <ChevronLeft size={22} />

                    </button>

                    <button

                        type="button"

                        className="wc-button"

                        onClick={currentWeek}

                    >

                        Today

                    </button>

                    <button

                        type="button"

                        className="wc-icon-button"

                        aria-label="Next week"

                        onClick={nextWeek}

                    >

                        <ChevronRight size={22} />

                    </button>

                </div>


                <div className="wc-week-label">

                    {data

                        ? `${formatCalendarDate(data.weekStart)}
                           – ${formatCalendarDate(data.weekEnd)}`

                        : formatCalendarDate(date)
                    }

                </div>


                <label className="wc-cancelled-toggle">

                    <input

                        type="checkbox"

                        checked={showCancelled}

                        onChange={event => {

                            setShowCancelled(
                                event.target.checked
                            );

                            setSelectedAppointment(null);
                        }}

                    />

                    Show cancelled

                </label>

            </div>


            {/* Loading */}

            {loading && (

                <div className="wc-loading">

                    <LoaderCircle

                        size={30}

                        className="wc-spin"

                    />

                    <p>Loading weekly appointments...</p>

                </div>
            )}


            {/* Error */}

            {!loading && error && (

                <div

                    className="wc-error"

                    role="alert"

                >

                    <AlertCircle size={24} />

                    <p>{error}</p>

                    <button

                        type="button"

                        className="wc-button"

                        onClick={refreshWeek}

                    >

                        Try Again

                    </button>

                </div>
            )}


            {/* Weekly Statistics */}

            {!loading && !error && data && (

                <>

                    <div className="wc-stats">

                        <div className="wc-stat">

                            <CalendarDays size={22} />

                            <div>

                                <span>Total Appointments</span>

                                <strong>

                                    {data.totalAppointments}

                                </strong>

                            </div>

                        </div>


                        <div className="wc-stat wc-stat-confirmed">

                            <CalendarCheck size={22} />

                            <div>

                                <span>Confirmed</span>

                                <strong>

                                    {data.confirmedAppointments}

                                </strong>

                            </div>

                        </div>


                        <div className="wc-stat wc-stat-completed">

                            <CheckCircle2 size={22} />

                            <div>

                                <span>Completed</span>

                                <strong>

                                    {data.completedAppointments}

                                </strong>

                            </div>

                        </div>


                        <div className="wc-stat wc-stat-cancelled">

                            <CalendarX size={22} />

                            <div>

                                <span>Cancelled</span>

                                <strong>

                                    {data.cancelledAppointments}

                                </strong>

                            </div>

                        </div>


                        <div className="wc-stat wc-stat-no-show">

                            <Users size={22} />

                            <div>

                                <span>No-show</span>

                                <strong>

                                    {data.noShowAppointments}

                                </strong>

                            </div>

                        </div>

                    </div>


                    {/* Status Legend */}

                    <div className="wc-legend">

                        <span>

                            <i className="wc-dot confirmed" />

                            Confirmed

                        </span>

                        <span>

                            <i className="wc-dot completed" />

                            Completed

                        </span>

                        <span>

                            <i className="wc-dot cancelled" />

                            Cancelled

                        </span>

                        <span>

                            <i className="wc-dot no-show" />

                            No-show

                        </span>

                    </div>


                    {/* Seven Day Calendar */}

                    <div className="wc-scroll">

                        <div className="wc-grid">

                            {data.days.map(day => {

                                const appointments =
                                    day.appointments.filter(

                                        appointment =>

                                            showCancelled

                                            || appointment.status
                                                !== "CANCELLED"
                                    );

                                return (

                                    <div

                                        key={day.date}

                                        className="wc-day"

                                    >

                                        {/* Day Header */}

                                        <button

                                            type="button"

                                            className="wc-day-header"

                                            onClick={() => {

                                                onOpenDay(day.date);
                                            }}

                                            title="Open daily calendar"

                                        >

                                            <span>

                                                {formatWeekday(day.date)}

                                            </span>

                                            <strong>

                                                {day.date.slice(8, 10)}

                                            </strong>

                                            <small>

                                                {appointments.length}

                                                {" appointments"}

                                            </small>

                                        </button>


                                        {/* Holiday */}

                                        {day.salonClosed && (

                                            <div className="wc-holiday">

                                                <CalendarX size={16} />

                                                <strong>Salon Closed</strong>

                                                <span>

                                                    {day.closureReason

                                                        || "Holiday"}

                                                </span>

                                            </div>
                                        )}


                                        {/* Appointment Cards */}

                                        <div className="wc-day-body">

                                            {appointments.length === 0

                                                && !day.salonClosed && (

                                                    <div className="wc-empty">

                                                        No appointments

                                                    </div>
                                                )
                                            }


                                            {appointments.map(
                                                appointment => (

                                                <button

                                                    type="button"

                                                    key={appointment.appointmentId}

                                                    className={

                                                        `wc-appointment wc-${appointment.status.toLowerCase()}`

                                                    }

                                                    onClick={() => {

                                                        openAppointment(
                                                            appointment
                                                        );
                                                    }}

                                                >

                                                    <span className="wc-time">

                                                        <Clock size={13} />

                                                        {formatAppointmentTime(

                                                            appointment.startTime
                                                        )}

                                                    </span>

                                                    <strong>

                                                        {appointment.serviceName}

                                                    </strong>

                                                    <span>

                                                        {appointment.customerName}

                                                    </span>

                                                    <span>

                                                        {appointment.stylistName}

                                                    </span>

                                                    <small>

                                                        {formatStatus(

                                                            appointment.status
                                                        )}

                                                    </small>

                                                </button>
                                            ))}

                                        </div>

                                    </div>
                                );
                            })}

                        </div>

                    </div>

                </>
            )}


            {/* Selected Appointment Details */}

            {selectedAppointment && (

                <section

                    className="wc-details"

                    aria-label="Appointment details"

                >

                    <div className="wc-details-header">

                        <div>

                            <h3>Appointment Details</h3>

                            <p>

                                {selectedAppointment.appointmentId}

                            </p>

                        </div>

                        <button

                            type="button"

                            className="wc-icon-button"

                            aria-label="Close appointment details"

                            onClick={() => {

                                setSelectedAppointment(null);
                            }}

                        >

                            <X size={22} />

                        </button>

                    </div>


                    <div className="wc-details-grid">

                        <div>

                            <span>Customer Name</span>

                            <strong>

                                {selectedAppointment.customerName}

                            </strong>

                        </div>


                        <div>

                            <span>Phone Number</span>

                            <strong>

                                {selectedAppointment.customerPhone}

                            </strong>

                        </div>


                        <div>

                            <span>Service</span>

                            <strong>

                                {selectedAppointment.serviceName}

                            </strong>

                        </div>


                        <div>

                            <span>Stylist</span>

                            <strong>

                                {selectedAppointment.stylistName}

                            </strong>

                        </div>


                        <div>

                            <span>Start Time</span>

                            <strong>

                                {formatAppointmentTime(

                                    selectedAppointment.startTime
                                )}

                            </strong>

                        </div>


                        <div>

                            <span>End Time</span>

                            <strong>

                                {formatAppointmentTime(

                                    selectedAppointment.endTime
                                )}

                            </strong>

                        </div>


                        <div>

                            <span>Duration</span>

                            <strong>

                                {selectedAppointment.durationMinutes}

                                {" minutes"}

                            </strong>

                        </div>


                        <div>

                            <span>Price</span>

                            <strong>

                                {formatPrice(

                                    selectedAppointment.price
                                )}

                            </strong>

                        </div>


                        <div>

                            <span>Status</span>

                            <strong>

                                {formatStatus(

                                    selectedAppointment.status
                                )}

                            </strong>

                        </div>


                        <div>

                            <span>Booking Source</span>

                            <strong>

                                {selectedAppointment.source

                                    .replaceAll("_", " ")}

                            </strong>

                        </div>

                    </div>


                    {selectedAppointment.notes && (

                        <div className="wc-notes">

                            <strong>Notes</strong>

                            <p>

                                {selectedAppointment.notes}

                            </p>

                        </div>
                    )}


                    <button

                        type="button"

                        className="wc-primary-button"

                        onClick={() => {

                            const appointmentDate =
                                new Intl.DateTimeFormat(

                                    "en-CA",

                                    {
                                        year: "numeric",
                                        month: "2-digit",
                                        day: "2-digit",
                                        timeZone: "Asia/Kolkata",
                                    }

                                ).formatToParts(

                                    new Date(
                                        selectedAppointment.startTime
                                    )
                                );

                            const year =
                                appointmentDate.find(
                                    part => part.type === "year"
                                )?.value;

                            const month =
                                appointmentDate.find(
                                    part => part.type === "month"
                                )?.value;

                            const day =
                                appointmentDate.find(
                                    part => part.type === "day"
                                )?.value;

                            if (year && month && day) {

                                onOpenDay(
                                    `${year}-${month}-${day}`
                                );
                            }
                        }}

                    >

                        <CalendarDays size={18} />

                        Manage in Day View

                    </button>

                </section>
            )}

        </section>
    );
}