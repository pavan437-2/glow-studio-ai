import {
    useCallback,
    useEffect,
    useRef,
    useState,
} from "react";

import { Link } from "react-router-dom";
import axios from "axios";

import {
    ArrowLeft,
    CalendarRange,
    CalendarDays,
    CalendarCheck,
    CalendarX,
    CheckCircle,
    Clock,
    RefreshCw,
    Users,
    UserX,
    UserPlus,
    IndianRupee,
    AlertCircle,
    X,
    Phone,
    Mail,
    Scissors,
    Search,
} from "lucide-react";

import {
    getDayView,
    getDayViewAppointment,
    updateAppointmentStatus,
} from "../services/dayViewService";

import type {
    DayViewResponse,
    DayViewAppointment,
    DayViewAppointmentStatus,
    DayViewSlotStatus,
} from "../types/dayView";

import WalkInBookingForm from "../components/WalkInBookingForm";

import type { BookingResponse } from "../types/appointment";

import "./AdminDayViewPage.css";

const SALON_TIME_ZONE = "Asia/Kolkata";

const SLOT_LABELS: Record<DayViewSlotStatus, string> = {
    AVAILABLE: "Available",
    BOOKED: "Booked",
    COMPLETED: "Completed",
    NO_SHOW: "No-show",
    BREAK: "Break",
    WEEKLY_OFF: "Weekly off",
    HOLIDAY: "Holiday",
    OUTSIDE_WORKING_HOURS: "Closed",
    PAST: "Past",
    INACTIVE: "Inactive",
    SCHEDULE_NOT_CONFIGURED: "No schedule",
    OUTSIDE_BOOKING_WINDOW: "Outside booking window",
};

function getToday(): string {

    const parts = new Intl.DateTimeFormat("en-GB", {
        timeZone: SALON_TIME_ZONE,
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
    }).formatToParts(new Date());

    const year = parts.find(
        part => part.type === "year"
    )?.value;

    const month = parts.find(
        part => part.type === "month"
    )?.value;

    const day = parts.find(
        part => part.type === "day"
    )?.value;

    return `${year}-${month}-${day}`;
}

function formatTime(value: string): string {

    return new Intl.DateTimeFormat("en-IN", {
        timeZone: SALON_TIME_ZONE,
        hour: "2-digit",
        minute: "2-digit",
        hour12: true,
    }).format(new Date(value));
}

function formatDate(value: string): string {

    return new Intl.DateTimeFormat("en-IN", {
        timeZone: SALON_TIME_ZONE,
        day: "numeric",
        month: "long",
        year: "numeric",
    }).format(new Date(value));
}

function formatCurrency(value: number): string {

    return new Intl.NumberFormat("en-IN", {
        style: "currency",
        currency: "INR",
        maximumFractionDigits: 2,
    }).format(value);
}

function formatStatus(value: string): string {

    return value.replaceAll("_", " ");
}

function getErrorMessage(error: unknown): string {

    if (axios.isAxiosError(error)) {

        const data = error.response?.data;

        if (typeof data?.message === "string") {
            return data.message;
        }

        if (typeof data?.detail === "string") {
            return data.detail;
        }

        if (error.response?.status === 409) {
            return "The appointment has changed. Please refresh.";
        }

        if (error.response?.status === 404) {
            return "The requested information was not found.";
        }

        if (!error.response) {
            return "Unable to connect to the backend.";
        }
    }

    return "Something went wrong. Please try again.";
}

function AdminDayViewPage() {

    // Walk-in booking form state.

    const [showWalkInForm, setShowWalkInForm] =
        useState(false);

    const [selectedDate, setSelectedDate] =
        useState(getToday);

    const [selectedStylist, setSelectedStylist] =
        useState("");

    const [data, setData] =
        useState<DayViewResponse | null>(null);

    const [loading, setLoading] =
        useState(true);

    const [loadingDetails, setLoadingDetails] =
        useState(false);

    const [updating, setUpdating] =
        useState(false);

    const [requiresRefresh, setRequiresRefresh] =
        useState(false);

    const [error, setError] =
        useState("");

    const [notice, setNotice] =
        useState("");

    const [search, setSearch] =
        useState("");

    const [statusFilter, setStatusFilter] =
        useState("");

    const [showFullDay, setShowFullDay] =
        useState(false);

    const [selectedAppointment, setSelectedAppointment] =
        useState<DayViewAppointment | null>(null);

    const [currentTime, setCurrentTime] =
        useState(() => Date.now());

    const requestSequence = useRef(0);

    const detailSequence = useRef(0);

    const operationLock = useRef(false);

    // Keep current time updated for status controls.

    useEffect(() => {

        const timer = window.setInterval(() => {

            setCurrentTime(Date.now());

        }, 30000);

        return () => window.clearInterval(timer);

    }, []);

    // Retrieve daily schedule.

    const loadDayView = useCallback(async () => {

        const sequence = ++requestSequence.current;

        setLoading(true);

        setError("");

        try {

            const response = await getDayView(
                selectedDate
            );

            if (sequence !== requestSequence.current) {
                return;
            }

            setData(response);

            setSelectedStylist(previous =>

                response.stylists.some(
                    stylist => stylist.stylistId === previous
                )

                    ? previous
                    : ""
            );

        } catch (error) {

            if (sequence === requestSequence.current) {

                setError(getErrorMessage(error));

                setData(null);
            }

        } finally {

            if (sequence === requestSequence.current) {

                setLoading(false);
            }
        }

    }, [selectedDate]);

    // Load daily schedule asynchronously.
    // Preserve the previously corrected useEffect.

    useEffect(() => {

        const sequenceRef = requestSequence;

        const timer = window.setTimeout(() => {

            void loadDayView();

        }, 0);

        return () => {

            window.clearTimeout(timer);

            sequenceRef.current++;
        };

    }, [loadDayView]);

    // Refresh the dashboard and selected appointment.

    async function refreshDashboard() {

        if (
            operationLock.current
            || showWalkInForm
        ) {
            return;
        }

        operationLock.current = true;

        setRequiresRefresh(true);

        setNotice("");

        try {

            if (selectedAppointment) {

                await openAppointment(
                    selectedAppointment.appointmentId
                );

            } else {

                setRequiresRefresh(false);
            }

            await loadDayView();

        } finally {

            operationLock.current = false;
        }
    }

    // Retrieve individual appointment details.

    async function openAppointment(
        appointmentId: string
    ) {

        if (showWalkInForm) {
            return;
        }

        const sequence = ++detailSequence.current;

        setLoadingDetails(true);

        setSelectedAppointment(null);

        setRequiresRefresh(true);

        setError("");

        try {

            const appointment =
                await getDayViewAppointment(
                    appointmentId
                );

            if (sequence !== detailSequence.current) {
                return;
            }

            setSelectedAppointment(appointment);

            setRequiresRefresh(false);

        } catch (error) {

            if (sequence === detailSequence.current) {

                setError(getErrorMessage(error));
            }

        } finally {

            if (sequence === detailSequence.current) {

                setLoadingDetails(false);
            }
        }
    }

    // Close appointment details.

    function closeAppointment() {

        if (updating) {
            return;
        }

        detailSequence.current++;

        setSelectedAppointment(null);

        setLoadingDetails(false);

        setRequiresRefresh(false);
    }

    // Corrected date selection function.

    function changeDate(value: string) {

        if (
            !value
            || updating
            || showWalkInForm
            || operationLock.current
        ) {
            return;
        }

        // Refresh when the selected date is unchanged.

        if (value === selectedDate) {

            void loadDayView();

            return;
        }

        requestSequence.current++;

        closeAppointment();

        setData(null);

        setLoading(true);

        setNotice("");

        setSelectedDate(value);
    }

    // Update appointment status.

    async function handleStatusUpdate(
        status: DayViewAppointmentStatus
    ) {

        if (
            !selectedAppointment
            || operationLock.current
            || requiresRefresh
            || loadingDetails
            || loading
            || showWalkInForm
        ) {
            return;
        }

        const confirmed = window.confirm(

            `Change this appointment to ${formatStatus(status)}? `
            + "This action cannot be undone."
        );

        if (!confirmed) {
            return;
        }

        operationLock.current = true;

        setUpdating(true);

        setError("");

        setNotice("");

        try {

            const response =
                await updateAppointmentStatus(

                    selectedAppointment.appointmentId,

                    { status }
                );

            setSelectedAppointment(response);

            setNotice(
                "Appointment status updated successfully."
            );

            await loadDayView();

        } catch (error) {

            setError(getErrorMessage(error));

            // Do not blindly retry an uncertain update.

            setRequiresRefresh(true);

        } finally {

            operationLock.current = false;

            setUpdating(false);
        }
    }

    // Open walk-in booking form.

    function openWalkInForm() {

        if (
            operationLock.current
            || updating
            || loadingDetails
            || loading
            || showWalkInForm
        ) {
            return;
        }

        closeAppointment();

        setError("");

        setNotice("");

        setShowWalkInForm(true);
    }

    // Close walk-in booking form.

    function closeWalkInForm() {

        setShowWalkInForm(false);

        void loadDayView();
    }

    // Handle successful walk-in booking.

    function handleWalkInSuccess(
        booking: BookingResponse
    ) {

        const parts = new Intl.DateTimeFormat("en-GB", {

            timeZone: SALON_TIME_ZONE,

            year: "numeric",

            month: "2-digit",

            day: "2-digit",

        }).formatToParts(new Date(booking.startTime));

        const year = parts.find(
            part => part.type === "year"
        )?.value;

        const month = parts.find(
            part => part.type === "month"
        )?.value;

        const day = parts.find(
            part => part.type === "day"
        )?.value;

        const bookingDate = `${year}-${month}-${day}`;

        setNotice(
            "Walk-in appointment created successfully."
        );

        setSelectedStylist("");

        setStatusFilter("");

        setSearch("");

        if (bookingDate === selectedDate) {

            void loadDayView();

        } else {

            requestSequence.current++;

            setData(null);

            setLoading(true);

            setSelectedDate(bookingDate);
        }

        // Do not close the form automatically.
        // The management token must remain visible
        // until the staff member closes the form.
    }

    // Filter stylists using actual backend data.

    const visibleStylists =

        data?.stylists.filter(stylist =>

            !selectedStylist

            || stylist.stylistId === selectedStylist

        ) ?? [];

    // Retrieve all appointments for visible stylists.

    const allAppointments = visibleStylists

        .flatMap(stylist => stylist.appointments)

        .sort((first, second) =>

            new Date(first.startTime).getTime()

            - new Date(second.startTime).getTime()
        );

    const filteredAppointments =
        allAppointments.filter(appointment => {

            const query = search.trim().toLowerCase();

            const matchesStatus =

                !statusFilter

                || appointment.status === statusFilter;

            const searchableText = [
                appointment.customerName,
                appointment.customerPhone,
                appointment.customerEmail,
                appointment.serviceName,
                appointment.stylistName,
                appointment.appointmentId,
            ].join(" ").toLowerCase();

            return matchesStatus

                && searchableText.includes(query);
        });

    // Generate timeline rows from backend slot data.

    const timeSlots = Array.from(

        new Set(

            visibleStylists.flatMap(stylist =>

                stylist.slots.map(
                    slot => slot.startTime
                )
            )
        )

    ).sort((first, second) =>

        new Date(first).getTime()

        - new Date(second).getTime()
    );

    const relevantTimeSlots = timeSlots.filter(time =>

        visibleStylists.some(stylist => {

            const slot = stylist.slots.find(

                item => item.startTime === time
            );

            return slot && [
                "AVAILABLE",
                "BOOKED",
                "COMPLETED",
                "NO_SHOW",
                "BREAK",
                "PAST",
                "OUTSIDE_BOOKING_WINDOW",
            ].includes(slot.status);
        })
    );

    const visibleTimeSlots = showFullDay

        ? timeSlots

        : relevantTimeSlots;

    const stats = data?.stats;

    const canCancel =

        selectedAppointment?.status === "CONFIRMED"

        && currentTime < new Date(
            selectedAppointment.startTime
        ).getTime();

    const canComplete =

        selectedAppointment?.status === "CONFIRMED"

        && currentTime >= new Date(
            selectedAppointment.endTime
        ).getTime();

    const canMarkNoShow =

        selectedAppointment?.status === "CONFIRMED"

        && currentTime >= new Date(
            selectedAppointment.startTime
        ).getTime();

    const controlsDisabled =

        updating

        || loading

        || loadingDetails

        || requiresRefresh

        || showWalkInForm;

    return (

        <div className="adv-page">

            {/* Back navigation */}

            {!showWalkInForm && (

                <Link
                    to="/admin"
                    className="adv-back-link"
                >

                    <ArrowLeft size={18} />

                    Back to Admin Dashboard

                </Link>

            )}

            {/* Header */}

            <div className="adv-header">

                <div>

                    <div className="adv-heading">

                        <CalendarRange size={30} />

                        <h1>
                            Daily Appointment Management
                        </h1>

                    </div>

                    <p>
                        Monitor daily bookings,
                        stylist schedules and
                        appointment statuses.
                    </p>

                </div>

                {/* Dashboard header actions */}

                <div className="adv-header-actions">

                    <button
                        type="button"
                        className="adv-button adv-primary"
                        disabled={
                            loading
                            || updating
                            || loadingDetails
                            || showWalkInForm
                        }
                        onClick={openWalkInForm}
                    >

                        <UserPlus size={18} />

                        Walk-In Booking

                    </button>

                    <button
                        type="button"
                        className="adv-button adv-secondary"
                        onClick={() => void refreshDashboard()}
                        disabled={
                            loading
                            || updating
                            || loadingDetails
                            || showWalkInForm
                        }
                    >

                        <RefreshCw size={17} />

                        Refresh

                    </button>

                </div>

            </div>

            {/* Walk-in booking form */}

            {showWalkInForm && (

                <WalkInBookingForm

                    initialDate={selectedDate}

                    onClose={closeWalkInForm}

                    onSuccess={handleWalkInSuccess}

                />

            )}

            {/* Hide dashboard while walk-in form is open */}

            <div hidden={showWalkInForm}>

                {/* Filters */}

                <div className="adv-filters">

                    <div className="adv-field">

                        <label htmlFor="adv-date">
                            Appointment Date
                        </label>

                        <input
                            id="adv-date"
                            type="date"
                            value={selectedDate}
                            disabled={updating}
                            onChange={event =>
                                changeDate(event.target.value)
                            }
                        />

                    </div>

                    <div className="adv-field">

                        <label htmlFor="adv-stylist">
                            Stylist
                        </label>

                        <select
                            id="adv-stylist"
                            value={selectedStylist}
                            disabled={loading || updating}
                            onChange={event =>
                                setSelectedStylist(
                                    event.target.value
                                )
                            }
                        >

                            <option value="">
                                All Stylists
                            </option>

                            {data?.stylists.map(stylist => (

                                <option
                                    key={stylist.stylistId}
                                    value={stylist.stylistId}
                                >

                                    {stylist.stylistName}

                                </option>

                            ))}

                        </select>

                    </div>

                    <button
                        type="button"
                        className="adv-button adv-secondary"
                        disabled={updating}
                        onClick={() => changeDate(getToday())}
                    >

                        <CalendarDays size={17} />

                        Today

                    </button>

                </div>

                {/* Messages */}

                {error && (

                    <div
                        className="adv-message adv-error"
                        role="alert"
                    >

                        <AlertCircle size={20} />

                        {error}

                    </div>

                )}

                {notice && (

                    <div
                        className="adv-message adv-success"
                        role="status"
                    >

                        <CheckCircle size={20} />

                        {notice}

                    </div>

                )}

                {loading && (

                    <div className="adv-empty">

                        Loading daily appointment schedule...

                    </div>

                )}

                {!loading && data && stats && (

                    <>

                        {/* Salon closure notice */}

                        {data.salonClosed && (

                            <div className="adv-message adv-warning">

                                <CalendarX size={24} />

                                <div>

                                    <strong>
                                        Salon closed on selected date
                                    </strong>

                                    <p>
                                        {data.closureReason
                                            || "Salon holiday"}
                                    </p>

                                </div>

                            </div>

                        )}

                        {/* Daily statistics */}

                        <div className="adv-section-heading">

                            <h2>Daily Overview</h2>

                            <p>
                                Statistics for all stylists
                                on the selected date.
                            </p>

                        </div>

                        <div className="adv-stats-grid">

                            <div className="adv-stat">

                                <CalendarDays size={24} />

                                <span>Total Appointments</span>

                                <strong>
                                    {stats.totalAppointments}
                                </strong>

                            </div>

                            <div className="adv-stat adv-blue">

                                <CalendarCheck size={24} />

                                <span>Confirmed</span>

                                <strong>
                                    {stats.confirmedAppointments}
                                </strong>

                            </div>

                            <div className="adv-stat adv-green">

                                <CheckCircle size={24} />

                                <span>Completed</span>

                                <strong>
                                    {stats.completedAppointments}
                                </strong>

                            </div>

                            <div className="adv-stat adv-red">

                                <CalendarX size={24} />

                                <span>Cancelled</span>

                                <strong>
                                    {stats.cancelledAppointments}
                                </strong>

                            </div>

                            <div className="adv-stat adv-orange">

                                <UserX size={24} />

                                <span>No-show / Other</span>

                                <strong>
                                    {stats.otherAppointments}
                                </strong>

                            </div>

                            <div className="adv-stat adv-cyan">

                                <IndianRupee size={24} />

                                <span>Expected Revenue</span>

                                <strong>
                                    {formatCurrency(
                                        stats.expectedRevenue
                                    )}
                                </strong>

                            </div>

                            <div className="adv-stat adv-green">

                                <IndianRupee size={24} />

                                <span>Completed Service Value</span>

                                <strong>
                                    {formatCurrency(
                                        stats.completedServiceValue
                                    )}
                                </strong>

                            </div>

                        </div>

                        {/* Stylist overview */}

                        <div className="adv-section-heading">

                            <h2>Stylist Overview</h2>

                            <p>
                                Working status and
                                appointment count.
                            </p>

                        </div>

                        <div className="adv-stylist-grid">

                            {visibleStylists.map(stylist => (

                                <div
                                    key={stylist.stylistId}
                                    className="adv-stylist-card"
                                >

                                    <Users size={23} />

                                    <h3>
                                        {stylist.stylistName}
                                    </h3>

                                    <span className={

                                        stylist.working

                                            ? "adv-working"

                                            : "adv-not-working"
                                    }>

                                        {stylist.working

                                            ? "Scheduled to work"

                                            : "Unavailable"}

                                    </span>

                                    {stylist.unavailableReason && (

                                        <p>
                                            {stylist.unavailableReason}
                                        </p>

                                    )}

                                    <p>

                                        {stylist.appointments.length}

                                        {" appointments"}

                                    </p>

                                </div>

                            ))}

                        </div>

                        {/* Timeline */}

                        <div className="adv-panel">

                            <div className="adv-panel-header">

                                <div>

                                    <h2>Daily Schedule</h2>

                                    <p>
                                        All times in IST ·
                                        {" "}
                                        {data.slotDurationMinutes}
                                        -minute intervals
                                    </p>

                                </div>

                                <label className="adv-checkbox">

                                    <input
                                        type="checkbox"
                                        checked={showFullDay}
                                        onChange={event =>
                                            setShowFullDay(
                                                event.target.checked
                                            )
                                        }
                                    />

                                    Show full day

                                </label>

                            </div>

                            <div className="adv-legend">

                                <span className="adv-slot available">
                                    Available
                                </span>

                                <span className="adv-slot booked">
                                    Booked
                                </span>

                                <span className="adv-slot completed">
                                    Completed
                                </span>

                                <span className="adv-slot no_show">
                                    No-show
                                </span>

                                <span className="adv-slot break">
                                    Break
                                </span>

                                <span className="adv-slot holiday">
                                    Holiday
                                </span>

                                <span className="adv-slot past">
                                    Past / Closed
                                </span>

                            </div>

                            {visibleTimeSlots.length === 0 ? (

                                <div className="adv-empty">

                                    No working schedule or
                                    appointments for this date.

                                    Enable "Show full day"
                                    to view unavailable periods.

                                </div>

                            ) : (

                                <div className="adv-table-wrapper">

                                    <table className="adv-schedule-table">

                                        <thead>

                                            <tr>

                                                <th>Time</th>

                                                {visibleStylists.map(
                                                    stylist => (

                                                    <th
                                                        key={stylist.stylistId}
                                                    >

                                                        {stylist.stylistName}

                                                    </th>

                                                ))}

                                            </tr>

                                        </thead>

                                        <tbody>

                                            {visibleTimeSlots.map(time => (

                                                <tr key={time}>

                                                    <td className="adv-time">

                                                        {formatTime(time)}

                                                    </td>

                                                    {visibleStylists.map(
                                                        stylist => {

                                                        const slot =
                                                            stylist.slots.find(
                                                                item =>
                                                                    item.startTime
                                                                    === time
                                                            );

                                                        if (!slot) {

                                                            return (

                                                                <td
                                                                    key={stylist.stylistId}
                                                                >

                                                                    —

                                                                </td>
                                                            );
                                                        }

                                                        const appointment =
                                                            stylist.appointments.find(
                                                                item =>
                                                                    item.appointmentId
                                                                    === slot.appointmentId
                                                            );

                                                        const label =

                                                            appointment?.serviceName

                                                            || SLOT_LABELS[slot.status];

                                                        return (

                                                            <td
                                                                key={stylist.stylistId}
                                                            >

                                                                {appointment ? (

                                                                    <button
                                                                        type="button"
                                                                        className={
                                                                            `adv-slot adv-slot-button ${slot.status.toLowerCase()}`
                                                                        }
                                                                        disabled={
                                                                            updating
                                                                            || loadingDetails
                                                                        }
                                                                        onClick={() =>
                                                                            void openAppointment(
                                                                                appointment.appointmentId
                                                                            )
                                                                        }
                                                                    >

                                                                        <strong>
                                                                            {label}
                                                                        </strong>

                                                                        <small>
                                                                            {appointment.customerName}
                                                                        </small>

                                                                    </button>

                                                                ) : (

                                                                    <div
                                                                        className={
                                                                            `adv-slot ${slot.status.toLowerCase()}`
                                                                        }
                                                                        title={
                                                                            slot.reason
                                                                            || label
                                                                        }
                                                                    >

                                                                        {label}

                                                                    </div>

                                                                )}

                                                            </td>

                                                        );
                                                    })}

                                                </tr>

                                            ))}

                                        </tbody>

                                    </table>

                                </div>

                            )}

                        </div>

                        {/* Appointment list */}

                        <div className="adv-panel">

                            <div className="adv-panel-header">

                                <div>

                                    <h2>Appointments</h2>

                                    <p>
                                        {filteredAppointments.length}
                                        {" appointment(s)"}
                                    </p>

                                </div>

                            </div>

                            <div className="adv-list-filters">

                                <div className="adv-search">

                                    <Search size={18} />

                                    <input
                                        type="search"
                                        aria-label="Search appointments"
                                        placeholder="Search customer, service or stylist..."
                                        value={search}
                                        onChange={event =>
                                            setSearch(event.target.value)
                                        }
                                    />

                                </div>

                                <select
                                    aria-label="Filter appointment status"
                                    value={statusFilter}
                                    onChange={event =>
                                        setStatusFilter(
                                            event.target.value
                                        )
                                    }
                                >

                                    <option value="">
                                        All Statuses
                                    </option>

                                    <option value="CONFIRMED">
                                        Confirmed
                                    </option>

                                    <option value="COMPLETED">
                                        Completed
                                    </option>

                                    <option value="CANCELLED">
                                        Cancelled
                                    </option>

                                    <option value="NO_SHOW">
                                        No-show
                                    </option>

                                </select>

                            </div>

                            {filteredAppointments.length === 0 ? (

                                <div className="adv-empty">

                                    No matching appointments found.

                                </div>

                            ) : (

                                <div className="adv-table-wrapper">

                                    <table className="adv-appointments-table">

                                        <thead>

                                            <tr>

                                                <th>Time</th>

                                                <th>Customer</th>

                                                <th>Service</th>

                                                <th>Stylist</th>

                                                <th>Price</th>

                                                <th>Source</th>

                                                <th>Status</th>

                                                <th>Action</th>

                                            </tr>

                                        </thead>

                                        <tbody>

                                            {filteredAppointments.map(
                                                appointment => (

                                                <tr
                                                    key={appointment.appointmentId}
                                                >

                                                    <td>

                                                        {formatTime(
                                                            appointment.startTime
                                                        )}

                                                    </td>

                                                    <td>

                                                        <strong>
                                                            {appointment.customerName}
                                                        </strong>

                                                        <small>
                                                            {appointment.customerPhone}
                                                        </small>

                                                    </td>

                                                    <td>
                                                        {appointment.serviceName}
                                                    </td>

                                                    <td>
                                                        {appointment.stylistName}
                                                    </td>

                                                    <td>

                                                        {formatCurrency(
                                                            appointment.price
                                                        )}

                                                    </td>

                                                    <td>

                                                        {formatStatus(
                                                            appointment.source
                                                        )}

                                                    </td>

                                                    <td>

                                                        <span className={

                                                            `adv-status ${appointment.status.toLowerCase()}`

                                                        }>

                                                            {formatStatus(
                                                                appointment.status
                                                            )}

                                                        </span>

                                                    </td>

                                                    <td>

                                                        <button
                                                            type="button"
                                                            className="adv-view-button"
                                                            disabled={
                                                                updating
                                                                || loadingDetails
                                                            }
                                                            onClick={() =>
                                                                void openAppointment(
                                                                    appointment.appointmentId
                                                                )
                                                            }
                                                        >

                                                            View

                                                        </button>

                                                    </td>

                                                </tr>

                                            ))}

                                        </tbody>

                                    </table>

                                </div>

                            )}

                        </div>

                    </>

                )}

                {/* Appointment details */}

                {loadingDetails && (

                    <div className="adv-panel">

                        Loading appointment details...

                    </div>

                )}

                {selectedAppointment && (

                    <div className="adv-details-panel">

                        <div className="adv-panel-header">

                            <div>

                                <h2>Appointment Details</h2>

                                <span className={

                                    `adv-status ${selectedAppointment.status.toLowerCase()}`

                                }>

                                    {formatStatus(
                                        selectedAppointment.status
                                    )}

                                </span>

                            </div>

                            <button
                                type="button"
                                className="adv-close-button"
                                aria-label="Close appointment details"
                                disabled={updating}
                                onClick={closeAppointment}
                            >

                                <X size={22} />

                            </button>

                        </div>

                        <div className="adv-detail-grid">

                            <div>

                                <label>Appointment ID</label>

                                <strong>
                                    {selectedAppointment.appointmentId}
                                </strong>

                            </div>

                            <div>

                                <label>
                                    <Users size={16} />
                                    Customer
                                </label>

                                <strong>
                                    {selectedAppointment.customerName}
                                </strong>

                            </div>

                            <div>

                                <label>
                                    <Phone size={16} />
                                    Phone
                                </label>

                                <strong>
                                    {selectedAppointment.customerPhone}
                                </strong>

                            </div>

                            <div>

                                <label>
                                    <Mail size={16} />
                                    Email
                                </label>

                                <strong>

                                    {selectedAppointment.customerEmail
                                        || "Not provided"}

                                </strong>

                            </div>

                            <div>

                                <label>
                                    <Scissors size={16} />
                                    Service
                                </label>

                                <strong>
                                    {selectedAppointment.serviceName}
                                </strong>

                            </div>

                            <div>

                                <label>Stylist</label>

                                <strong>
                                    {selectedAppointment.stylistName}
                                </strong>

                            </div>

                            <div>

                                <label>
                                    <CalendarDays size={16} />
                                    Date
                                </label>

                                <strong>

                                    {formatDate(
                                        selectedAppointment.startTime
                                    )}

                                </strong>

                            </div>

                            <div>

                                <label>
                                    <Clock size={16} />
                                    Time
                                </label>

                                <strong>

                                    {formatTime(
                                        selectedAppointment.startTime
                                    )}

                                    {" – "}

                                    {formatTime(
                                        selectedAppointment.endTime
                                    )}

                                </strong>

                            </div>

                            <div>

                                <label>Duration</label>

                                <strong>

                                    {selectedAppointment.durationMinutes}

                                    {" minutes"}

                                </strong>

                            </div>

                            <div>

                                <label>Price</label>

                                <strong>

                                    {formatCurrency(
                                        selectedAppointment.price
                                    )}

                                </strong>

                            </div>

                            <div>

                                <label>Booking Source</label>

                                <strong>

                                    {formatStatus(
                                        selectedAppointment.source
                                    )}

                                </strong>

                            </div>

                            <div>

                                <label>Notes</label>

                                <strong>

                                    {selectedAppointment.notes
                                        || "No notes"}

                                </strong>

                            </div>

                        </div>

                        {requiresRefresh && (

                            <div className="adv-message adv-warning">

                                Please refresh before making
                                another appointment update.

                            </div>

                        )}

                        {selectedAppointment.status === "CONFIRMED" && (

                            <div className="adv-detail-actions">

                                <button
                                    type="button"
                                    className="adv-button adv-complete"
                                    disabled={
                                        controlsDisabled || !canComplete
                                    }
                                    onClick={() =>
                                        void handleStatusUpdate("COMPLETED")
                                    }
                                >

                                    <CheckCircle size={17} />

                                    Mark Completed

                                </button>

                                <button
                                    type="button"
                                    className="adv-button adv-cancel"
                                    disabled={
                                        controlsDisabled || !canCancel
                                    }
                                    onClick={() =>
                                        void handleStatusUpdate("CANCELLED")
                                    }
                                >

                                    <CalendarX size={17} />

                                    Cancel Appointment

                                </button>

                                <button
                                    type="button"
                                    className="adv-button adv-no-show"
                                    disabled={
                                        controlsDisabled || !canMarkNoShow
                                    }
                                    onClick={() =>
                                        void handleStatusUpdate("NO_SHOW")
                                    }
                                >

                                    <UserX size={17} />

                                    Mark No-show

                                </button>

                            </div>

                        )}

                        {selectedAppointment.status !== "CONFIRMED" && (

                            <p className="adv-final-status">

                                This appointment has a final status
                                and cannot be reopened.

                            </p>

                        )}

                        {updating && (

                            <p>Updating appointment...</p>

                        )}

                    </div>

                )}

            </div>

        </div>
    );
}

export default AdminDayViewPage;