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
import WeeklyCalendar from "../components/WeeklyCalendar";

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

    return getSalonDate(new Date());
}

function getSalonDate(value: Date): string {

    const parts = new Intl.DateTimeFormat("en-GB", {
        timeZone: SALON_TIME_ZONE,
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
    }).formatToParts(value);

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

        if (error.response?.status === 401) {
            return "Your administrator session has expired.";
        }

        if (error.response?.status === 403) {
            return "You are not authorized to perform this action.";
        }

        if (!error.response) {
            return "Unable to connect to the backend.";
        }
    }

    return "Something went wrong. Please try again.";
}

function AdminDayViewPage() {

    // Calendar view state.

    const [calendarView, setCalendarView] =
        useState<"DAY" | "WEEK">("DAY");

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
            }

        } finally {

            if (sequence === requestSequence.current) {

                setLoading(false);
            }
        }

    }, [selectedDate]);

    // Load daily appointments only in Day View.
    // Preserve the previous ESLint fix.

    useEffect(() => {

        if (calendarView !== "DAY") {

            return;
        }

        const sequenceRef = requestSequence;

        const timer = window.setTimeout(() => {

            void loadDayView();

        }, 0);

        return () => {

            window.clearTimeout(timer);

            sequenceRef.current++;
        };

    }, [loadDayView, calendarView]);

    // Refresh the dashboard and selected appointment.

    async function refreshDashboard() {

        if (
            operationLock.current
            || showWalkInForm
            || calendarView !== "DAY"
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

        if (
            showWalkInForm
            || calendarView !== "DAY"
        ) {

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

    // Change selected date.

    function changeDate(value: string) {

        if (
            !value
            || updating
            || showWalkInForm
            || operationLock.current
        ) {

            return;
        }

        // Week View manages its own API requests.

        if (calendarView === "WEEK") {

            closeAppointment();

            setNotice("");

            setSelectedDate(value);

            return;
        }

        // Refresh when the selected date is unchanged.

        if (value === selectedDate) {

            void loadDayView();

            return;
        }

        requestSequence.current++;

        closeAppointment();

        setLoading(true);

        setError("");

        setNotice("");

        // Keep existing stylist options available
        // while the next date is loading.

        setSelectedDate(value);
    }

    // Switch between Day View and Week View.

    function changeCalendarView(
        view: "DAY" | "WEEK"
    ) {

        if (
            updating
            || loadingDetails
            || showWalkInForm
            || operationLock.current
            || view === calendarView
        ) {

            return;
        }

        requestSequence.current++;

        closeAppointment();

        setError("");

        setNotice("");

        if (view === "DAY") {

            setLoading(true);

        } else {

            setLoading(false);
        }

        setCalendarView(view);
    }

    // Open a specific date from Weekly Calendar.

    function handleOpenDay(date: string) {

        if (
            !date
            || updating
            || showWalkInForm
            || operationLock.current
        ) {

            return;
        }

        requestSequence.current++;

        closeAppointment();

        setError("");

        setNotice("");

        setLoading(true);

        setSelectedDate(date);

        setCalendarView("DAY");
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
            || calendarView !== "DAY"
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

                    {
                        status,
                    }
                );

            setSelectedAppointment(response);

            setRequiresRefresh(false);

            setNotice(
                "Appointment status updated successfully."
            );

            await loadDayView();

        } catch (error) {

            setError(getErrorMessage(error));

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
            || loading
            || loadingDetails
            || showWalkInForm
            || calendarView !== "DAY"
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

        if (calendarView === "DAY") {

            void loadDayView();
        }
    }

    // Handle successful walk-in booking.

    function handleWalkInSuccess(
        booking: BookingResponse
    ) {

        const bookingDate = getSalonDate(
            new Date(booking.startTime)
        );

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

            setLoading(true);

            setSelectedDate(bookingDate);
        }

        // Do not close the form automatically.
        // The management token must remain visible
        // until the administrator closes the form.
    }

    // Filter stylists.

    const visibleStylists =

        data?.stylists.filter(stylist =>

            !selectedStylist
            || stylist.stylistId === selectedStylist

        ) ?? [];

    // Collect appointments for selected stylists.

    const allAppointments = visibleStylists

        .flatMap(stylist => stylist.appointments)

        .sort((first, second) =>

            new Date(first.startTime).getTime()

            - new Date(second.startTime).getTime()
        );

    // Search and filter appointment list.

    const normalizedSearch =
        search.trim().toLowerCase();

    const filteredAppointments =
        allAppointments.filter(appointment => {

            const matchesStatus =

                !statusFilter

                || appointment.status === statusFilter;

            const matchesSearch =

                !normalizedSearch

                || [

                    appointment.appointmentId,

                    appointment.customerName,

                    appointment.customerPhone,

                    appointment.customerEmail ?? "",

                    appointment.serviceName,

                    appointment.stylistName,

                ].some(value =>

                    value.toLowerCase().includes(
                        normalizedSearch
                    )
                );

            return matchesStatus && matchesSearch;
        });

    // Generate unique time slots.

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

    const relevantStatuses: DayViewSlotStatus[] = [

        "AVAILABLE",

        "BOOKED",

        "COMPLETED",

        "NO_SHOW",

        "BREAK",

        "PAST",

        "OUTSIDE_BOOKING_WINDOW",
    ];

    const visibleTimeSlots = showFullDay

        ? timeSlots

        : timeSlots.filter(time =>

            visibleStylists.some(stylist =>

                stylist.slots.some(slot =>

                    slot.startTime === time

                    && relevantStatuses.includes(
                        slot.status
                    )
                )
            )
        );

    // Prevent updates while another operation is running.

    const controlsDisabled =

        updating

        || loading

        || loadingDetails

        || requiresRefresh

        || showWalkInForm

        || calendarView !== "DAY";

    // Appointment status transition rules.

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

    // Do not display stale daily appointments
    // for a newly selected date.

    const currentDayData =

        data?.date === selectedDate

            ? data

            : null;

    return (

        <div className="adv-page">

            {/* Back to Admin Dashboard */}

            {!showWalkInForm && (

                <Link
                    to="/admin"
                    className="adv-back-link"
                >

                    <ArrowLeft size={18} />

                    Back to Admin Dashboard

                </Link>

            )}

            {/* Page heading */}

            <div className="adv-header">

                <div>

                    <div className="adv-title">

                        <CalendarRange size={30} />

                        <h1>

                            Appointment Management

                        </h1>

                    </div>

                    <p>

                        Manage salon appointments,
                        stylist schedules and walk-in bookings.

                    </p>

                </div>

                {/* Day View header actions */}

                {calendarView === "DAY" && (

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
                            disabled={
                                loading
                                || updating
                                || loadingDetails
                                || showWalkInForm
                            }
                            onClick={() =>

                                void refreshDashboard()
                            }
                        >

                            <RefreshCw size={17} />

                            Refresh

                        </button>

                    </div>

                )}

            </div>

            {/* Day View and Week View switch */}

            {!showWalkInForm && (

                <div className="wc-view-switch">

                    <button

                        type="button"

                        aria-pressed={
                            calendarView === "DAY"
                        }

                        className={
                            calendarView === "DAY"
                                ? "active"
                                : ""
                        }

                        disabled={
                            updating
                            || loadingDetails
                        }

                        onClick={() => {

                            changeCalendarView("DAY");
                        }}

                    >

                        Day View

                    </button>

                    <button

                        type="button"

                        aria-pressed={
                            calendarView === "WEEK"
                        }

                        className={
                            calendarView === "WEEK"
                                ? "active"
                                : ""
                        }

                        disabled={
                            loading
                            || updating
                            || loadingDetails
                        }

                        onClick={() => {

                            changeCalendarView("WEEK");
                        }}

                    >

                        Week View

                    </button>

                </div>

            )}

            {/* Walk-in booking form */}

            {showWalkInForm && (

                <WalkInBookingForm

                    initialDate={selectedDate}

                    onClose={closeWalkInForm}

                    onSuccess={handleWalkInSuccess}

                />

            )}

            {/* Keep dashboard hidden during walk-in booking */}

            <div hidden={showWalkInForm}>

                {/* Shared date and stylist filters */}

                <div className="adv-filters">

                    <div className="adv-filter-field">

                        <label htmlFor="adv-date">

                            <CalendarDays size={17} />

                            Select Date

                        </label>

                        <input

                            id="adv-date"

                            type="date"

                            value={selectedDate}

                            disabled={
                                updating
                                || (
                                    calendarView === "DAY"
                                    && loading
                                )
                            }

                            onChange={event => {

                                changeDate(
                                    event.target.value
                                );
                            }}

                        />

                    </div>

                    <div className="adv-filter-field">

                        <label htmlFor="adv-stylist">

                            <Users size={17} />

                            Select Stylist

                        </label>

                        <select

                            id="adv-stylist"

                            value={selectedStylist}

                            disabled={
                                updating
                                || loadingDetails
                                || (
                                    calendarView === "DAY"
                                    && loading
                                )
                            }

                            onChange={event => {

                                if (operationLock.current) {

                                    return;
                                }

                                closeAppointment();

                                setSelectedStylist(
                                    event.target.value
                                );
                            }}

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

                        disabled={
                            updating
                            || (
                                calendarView === "DAY"
                                && loading
                            )
                        }

                        onClick={() => {

                            changeDate(getToday());
                        }}

                    >

                        Today

                    </button>

                </div>

                {/* Conditional calendar rendering */}

                {calendarView === "DAY" ? (

                    <>

                        {/* Error messages */}

                        {error && (

                            <div

                                className="adv-message adv-error"

                                role="alert"

                            >

                                <AlertCircle size={20} />

                                {error}

                            </div>

                        )}

                        {/* Success messages */}

                        {notice && (

                            <div

                                className="adv-message adv-success"

                                role="status"

                            >

                                <CheckCircle size={20} />

                                {notice}

                            </div>

                        )}

                        {/* Loading indicator */}

                        {loading && (

                            <div className="adv-panel">

                                <p>

                                    Loading daily appointments...

                                </p>

                            </div>

                        )}

                        {!loading && currentDayData && (

                            <>

                                {/* Salon closure information */}

                                {currentDayData.salonClosed && (

                                    <div className="adv-message adv-warning">

                                        <CalendarX size={20} />

                                        <div>

                                            <strong>

                                                Salon Closed

                                            </strong>

                                            <p>

                                                {currentDayData.closureReason
                                                    || "The salon is closed on this date."}

                                            </p>

                                        </div>

                                    </div>

                                )}

                                {/* Daily appointment statistics */}

                                <div className="adv-stats-grid">

                                    <div className="adv-stat-card">

                                        <CalendarRange size={22} />

                                        <span>

                                            Total Appointments

                                        </span>

                                        <strong>

                                            {currentDayData.stats.totalAppointments}

                                        </strong>

                                    </div>

                                    <div className="adv-stat-card">

                                        <CalendarCheck size={22} />

                                        <span>

                                            Confirmed

                                        </span>

                                        <strong>

                                            {currentDayData.stats.confirmedAppointments}

                                        </strong>

                                    </div>

                                    <div className="adv-stat-card">

                                        <CheckCircle size={22} />

                                        <span>

                                            Completed

                                        </span>

                                        <strong>

                                            {currentDayData.stats.completedAppointments}

                                        </strong>

                                    </div>

                                    <div className="adv-stat-card">

                                        <CalendarX size={22} />

                                        <span>

                                            Cancelled

                                        </span>

                                        <strong>

                                            {currentDayData.stats.cancelledAppointments}

                                        </strong>

                                    </div>

                                    <div className="adv-stat-card">

                                        <UserX size={22} />

                                        <span>

                                            Other Appointments

                                        </span>

                                        <strong>

                                            {currentDayData.stats.otherAppointments}

                                        </strong>

                                    </div>

                                    <div className="adv-stat-card">

                                        <IndianRupee size={22} />

                                        <span>

                                            Expected Revenue

                                        </span>

                                        <strong>

                                            {formatCurrency(
                                                currentDayData.stats.expectedRevenue
                                            )}

                                        </strong>

                                    </div>

                                    <div className="adv-stat-card">

                                        <IndianRupee size={22} />

                                        <span>

                                            Completed Service Value

                                        </span>

                                        <strong>

                                            {formatCurrency(
                                                currentDayData.stats.completedServiceValue
                                            )}

                                        </strong>

                                    </div>

                                </div>

                                {/* Stylist overview */}

                                <div className="adv-panel">

                                    <div className="adv-panel-header">

                                        <div>

                                            <h2>

                                                Stylist Overview

                                            </h2>

                                            <p>

                                                Working status and daily
                                                appointment information.

                                            </p>

                                        </div>

                                        <Users size={22} />

                                    </div>

                                    {visibleStylists.length === 0 ? (

                                        <p>

                                            No stylists available.

                                        </p>

                                    ) : (

                                        <div className="adv-stylist-grid">

                                            {visibleStylists.map(stylist => (

                                                <div

                                                    key={stylist.stylistId}

                                                    className="adv-stylist-card"

                                                >

                                                    <div className="adv-stylist-header">

                                                        <h3>

                                                            {stylist.stylistName}

                                                        </h3>

                                                        <span className={

                                                            stylist.working

                                                                ? "adv-status confirmed"

                                                                : "adv-status cancelled"

                                                        }>

                                                            {stylist.working

                                                                ? "Working"

                                                                : "Unavailable"}

                                                        </span>

                                                    </div>

                                                    {!stylist.working && (

                                                        <p>

                                                            {stylist.unavailableReason
                                                                || "Not working on this date."}

                                                        </p>

                                                    )}

                                                    <div className="adv-stylist-info">

                                                        <span>

                                                            Total Appointments

                                                        </span>

                                                        <strong>

                                                            {stylist.appointments.length}

                                                        </strong>

                                                    </div>

                                                    <div className="adv-stylist-info">

                                                        <span>

                                                            Confirmed

                                                        </span>

                                                        <strong>

                                                            {stylist.appointments.filter(

                                                                appointment =>

                                                                    appointment.status === "CONFIRMED"

                                                            ).length}

                                                        </strong>

                                                    </div>

                                                    <div className="adv-stylist-info">

                                                        <span>

                                                            Available Slots

                                                        </span>

                                                        <strong>

                                                            {stylist.slots.filter(

                                                                slot =>

                                                                    slot.status === "AVAILABLE"

                                                            ).length}

                                                        </strong>

                                                    </div>

                                                </div>

                                            ))}

                                        </div>

                                    )}

                                </div>

                                {/* Daily appointment calendar */}

                                <div className="adv-panel">

                                    <div className="adv-panel-header">

                                        <div>

                                            <h2>

                                                Daily Appointment Calendar

                                            </h2>

                                            <p>

                                                {formatDate(selectedDate)}

                                                {" · "}

                                                {currentDayData.slotDurationMinutes}

                                                {" minute slots"}

                                                {" · "}

                                                {currentDayData.timeZone}

                                            </p>

                                        </div>

                                        <label className="adv-checkbox">

                                            <input

                                                type="checkbox"

                                                checked={showFullDay}

                                                onChange={event => {

                                                    setShowFullDay(
                                                        event.target.checked
                                                    );
                                                }}

                                            />

                                            Show full day

                                        </label>

                                    </div>

                                    {/* Calendar legend */}

                                    <div className="adv-legend">

                                        <span className="adv-legend-item">

                                            <span className="adv-slot available" />

                                            Available

                                        </span>

                                        <span className="adv-legend-item">

                                            <span className="adv-slot booked" />

                                            Booked

                                        </span>

                                        <span className="adv-legend-item">

                                            <span className="adv-slot completed" />

                                            Completed

                                        </span>

                                        <span className="adv-legend-item">

                                            <span className="adv-slot no-show" />

                                            No-show

                                        </span>

                                        <span className="adv-legend-item">

                                            <span className="adv-slot break" />

                                            Break

                                        </span>

                                        <span className="adv-legend-item">

                                            <span className="adv-slot past" />

                                            Past

                                        </span>

                                        <span className="adv-legend-item">

                                            <span className="adv-slot outside-working-hours" />

                                            Closed

                                        </span>

                                    </div>

                                    {visibleStylists.length === 0

                                        || visibleTimeSlots.length === 0 ? (

                                        <div className="adv-empty">

                                            No schedule available for
                                            the selected date.

                                        </div>

                                    ) : (

                                        <div className="adv-table-wrapper">

                                            <table className="adv-calendar-table">

                                                <thead>

                                                    <tr>

                                                        <th>

                                                            Time

                                                        </th>

                                                        {visibleStylists.map(stylist => (

                                                            <th key={stylist.stylistId}>

                                                                {stylist.stylistName}

                                                            </th>

                                                        ))}

                                                    </tr>

                                                </thead>

                                                <tbody>

                                                    {visibleTimeSlots.map(time => (

                                                        <tr key={time}>

                                                            <td className="adv-time-cell">

                                                                {formatTime(time)}

                                                            </td>

                                                            {visibleStylists.map(stylist => {

                                                                const slot = stylist.slots.find(

                                                                    item => item.startTime === time
                                                                );

                                                                if (!slot) {

                                                                    return (

                                                                        <td key={stylist.stylistId}>

                                                                            <span>

                                                                                —

                                                                            </span>

                                                                        </td>

                                                                    );
                                                                }

                                                                const appointment =

                                                                    stylist.appointments.find(

                                                                        item =>

                                                                            item.appointmentId
                                                                            === slot.appointmentId
                                                                    );

                                                                const slotClass =

                                                                    slot.status

                                                                        .toLowerCase()

                                                                        .replaceAll("_", "-");

                                                                return (

                                                                    <td key={stylist.stylistId}>

                                                                        {slot.appointmentId ? (

                                                                            <button

                                                                                type="button"

                                                                                className={

                                                                                    `adv-slot ${slotClass}`
                                                                                }

                                                                                disabled={
                                                                                    updating
                                                                                    || loadingDetails
                                                                                }

                                                                                title={
                                                                                    slot.reason
                                                                                    || SLOT_LABELS[slot.status]
                                                                                }

                                                                                onClick={() => {

                                                                                    if (
                                                                                        operationLock.current
                                                                                        || !slot.appointmentId
                                                                                    ) {

                                                                                        return;
                                                                                    }

                                                                                    void openAppointment(
                                                                                        slot.appointmentId
                                                                                    );
                                                                                }}

                                                                            >

                                                                                <strong>

                                                                                    {appointment?.customerName

                                                                                        || SLOT_LABELS[slot.status]}

                                                                                </strong>

                                                                                {appointment && (

                                                                                    <span>

                                                                                        {appointment.serviceName}

                                                                                    </span>

                                                                                )}

                                                                            </button>

                                                                        ) : (

                                                                            <div

                                                                                className={

                                                                                    `adv-slot ${slotClass}`
                                                                                }

                                                                                title={
                                                                                    slot.reason
                                                                                    || SLOT_LABELS[slot.status]
                                                                                }

                                                                            >

                                                                                {SLOT_LABELS[slot.status]}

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

                                            <h2>

                                                Appointment List

                                            </h2>

                                            <p>

                                                {filteredAppointments.length}

                                                {" of "}

                                                {allAppointments.length}

                                                {" appointments"}

                                            </p>

                                        </div>

                                    </div>

                                    {/* Appointment list filters */}

                                    <div className="adv-list-filters">

                                        <div className="adv-search">

                                            <Search size={18} />

                                            <input

                                                type="search"

                                                aria-label="Search appointments"

                                                placeholder="Search customer, service, stylist..."

                                                value={search}

                                                onChange={event => {

                                                    setSearch(
                                                        event.target.value
                                                    );
                                                }}

                                            />

                                        </div>

                                        <select

                                            aria-label="Filter appointment status"

                                            value={statusFilter}

                                            onChange={event => {

                                                setStatusFilter(
                                                    event.target.value
                                                );
                                            }}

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

                                            No appointments found.

                                        </div>

                                    ) : (

                                        <div className="adv-table-wrapper">

                                            <table className="adv-appointment-table">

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

                                                    {filteredAppointments.map(appointment => (

                                                        <tr key={appointment.appointmentId}>

                                                            <td>

                                                                {formatTime(
                                                                    appointment.startTime
                                                                )}

                                                                {" – "}

                                                                {formatTime(
                                                                    appointment.endTime
                                                                )}

                                                            </td>

                                                            <td>

                                                                <strong>

                                                                    {appointment.customerName}

                                                                </strong>

                                                                <div>

                                                                    {appointment.customerPhone}

                                                                </div>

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

                                                                    className="adv-button adv-secondary"

                                                                    disabled={
                                                                        updating
                                                                        || loadingDetails
                                                                    }

                                                                    onClick={() => {

                                                                        if (operationLock.current) {

                                                                            return;
                                                                        }

                                                                        void openAppointment(
                                                                            appointment.appointmentId
                                                                        );
                                                                    }}

                                                                >

                                                                    View Details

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

                        {/* Appointment details loading */}

                        {loadingDetails && (

                            <div className="adv-panel">

                                Loading appointment details...

                            </div>

                        )}

                        {/* Selected appointment details */}

                        {selectedAppointment && (

                            <div className="adv-details-panel">

                                <div className="adv-panel-header">

                                    <div>

                                        <h2>

                                            Appointment Details

                                        </h2>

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

                                        <label>

                                            Appointment ID

                                        </label>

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

                                        <label>

                                            Stylist

                                        </label>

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

                                        <label>

                                            Duration

                                        </label>

                                        <strong>

                                            {selectedAppointment.durationMinutes}

                                            {" minutes"}

                                        </strong>

                                    </div>

                                    <div>

                                        <label>

                                            Price

                                        </label>

                                        <strong>

                                            {formatCurrency(
                                                selectedAppointment.price
                                            )}

                                        </strong>

                                    </div>

                                    <div>

                                        <label>

                                            Booking Source

                                        </label>

                                        <strong>

                                            {formatStatus(
                                                selectedAppointment.source
                                            )}

                                        </strong>

                                    </div>

                                    <div>

                                        <label>

                                            Notes

                                        </label>

                                        <strong>

                                            {selectedAppointment.notes
                                                || "No notes"}

                                        </strong>

                                    </div>

                                </div>

                                {/* Refresh required warning */}

                                {requiresRefresh && (

                                    <div className="adv-message adv-warning">

                                        Please refresh before making
                                        another appointment update.

                                    </div>

                                )}

                                {/* Appointment status actions */}

                                {selectedAppointment.status === "CONFIRMED" && (

                                    <div className="adv-detail-actions">

                                        <button

                                            type="button"

                                            className="adv-button adv-complete"

                                            disabled={
                                                controlsDisabled
                                                || !canComplete
                                            }

                                            onClick={() =>

                                                void handleStatusUpdate(
                                                    "COMPLETED"
                                                )
                                            }

                                        >

                                            <CheckCircle size={17} />

                                            Mark Completed

                                        </button>

                                        <button

                                            type="button"

                                            className="adv-button adv-cancel"

                                            disabled={
                                                controlsDisabled
                                                || !canCancel
                                            }

                                            onClick={() =>

                                                void handleStatusUpdate(
                                                    "CANCELLED"
                                                )
                                            }

                                        >

                                            <CalendarX size={17} />

                                            Cancel Appointment

                                        </button>

                                        <button

                                            type="button"

                                            className="adv-button adv-no-show"

                                            disabled={
                                                controlsDisabled
                                                || !canMarkNoShow
                                            }

                                            onClick={() =>

                                                void handleStatusUpdate(
                                                    "NO_SHOW"
                                                )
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

                                    <p>

                                        Updating appointment...

                                    </p>

                                )}

                            </div>

                        )}

                    </>

                ) : (

                    /* Weekly Calendar */

                    <WeeklyCalendar

                        date={selectedDate}

                        stylistId={
                            selectedStylist || undefined
                        }

                        onDateChange={changeDate}

                        onOpenDay={handleOpenDay}

                    />

                )}

            </div>

        </div>
    );
}

export default AdminDayViewPage;