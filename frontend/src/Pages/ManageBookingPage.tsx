import { useEffect, useRef, useState } from "react";
import type { SubmitEvent } from "react";

import axios from "axios";

import {
    CalendarClock,
    CalendarX,
    Search,
    KeyRound,
    CheckCircle2,
    AlertCircle,
    RefreshCw,
    Eye,
    EyeOff,
    ArrowLeft,
} from "lucide-react";

import { Link } from "react-router-dom";

import type {
    AppointmentDetailsResponse,
} from "../types/appointment";

import type {
    AvailableSlot,
} from "../types/availability";

import {
    lookupAppointment,
    getRescheduleAvailability,
    cancelAppointment,
    rescheduleAppointment,
} from "../services/appointmentService";

import {
    getSalonDate,
    formatAppointmentDate,
    formatAppointmentTime,
    formatPrice,
} from "../utils/dateTime";

import "./ManageBookingPage.css";

export default function ManageBookingPage() {

    // Appointment credentials

    const [appointmentId, setAppointmentId] =
        useState("");

    const [managementToken, setManagementToken] =
        useState("");

    const [showToken, setShowToken] =
        useState(false);

    // Retrieved appointment

    const [appointment, setAppointment] =
        useState<AppointmentDetailsResponse | null>(null);

    // Rescheduling information

    const [showReschedule, setShowReschedule] =
        useState(false);

    const [newDate, setNewDate] =
        useState(() => getSalonDate());

    const [slots, setSlots] =
        useState<AvailableSlot[]>([]);

    const [selectedSlot, setSelectedSlot] =
        useState<AvailableSlot | null>(null);

    // Confirmation state

    const [confirmation, setConfirmation] =
        useState<"cancel" | "reschedule" | null>(null);

    // Loading states

    const [loadingAppointment, setLoadingAppointment] =
        useState(false);

    const [loadingSlots, setLoadingSlots] =
        useState(false);

    const [processing, setProcessing] =
        useState(false);

    // Messages

    const [error, setError] =
        useState("");

    const [slotError, setSlotError] =
        useState("");

    const [success, setSuccess] =
        useState("");

    const [uncertainUpdate, setUncertainUpdate] =
        useState(false);

    const [currentTime, setCurrentTime] = useState(() => Date.now());

    // Prevent outdated availability responses

    const availabilityController =
        useRef<AbortController | null>(null);

    const actionLock = useRef(false);

    useEffect(() => {
        return () => {
            availabilityController.current?.abort();
        };
    }, []);

    useEffect(() => {
        const timer = window.setInterval(() => {
            setCurrentTime(Date.now());
        }, 1000);
        return () => window.clearInterval(timer);
    }, []);

    const busy =
        loadingAppointment || processing;

    const canModify =
        appointment?.status === "CONFIRMED" &&
        new Date(appointment.startTime).getTime() >
            currentTime &&
        !uncertainUpdate;

    // 1. Extract a readable error message

    function getErrorMessage(
        err: unknown,
        fallback: string
    ): string {

        if (axios.isAxiosError(err)) {

            if (err.response?.status === 404) {
                return "Appointment not found or invalid management token.";
            }

            const message =
                err.response?.data?.message ||
                err.response?.data?.detail;

            if (typeof message === "string") {
                return message;
            }
        }

        return fallback;
    }

    // 2. Reset rescheduling information

    function resetReschedule() {

        availabilityController.current?.abort();

        setShowReschedule(false);
        setSlots([]);
        setSelectedSlot(null);
        setLoadingSlots(false);
        setSlotError("");
        setConfirmation(null);
    }

    // 3. Retrieve appointment

    async function handleLookup(
        event: SubmitEvent<HTMLFormElement>
    ) {

        event.preventDefault();

        if (actionLock.current) {
            return;
        }

        setError("");
        setSuccess("");

        const id = appointmentId.trim();
        const token = managementToken.trim();

        if (!id) {
            setError("Please enter your appointment ID.");
            return;
        }

        if (!/^[A-Za-z0-9_-]{43}$/.test(token)) {
            setError("Please enter a valid 43-character management token.");
            return;
        }

        actionLock.current = true;

        setLoadingAppointment(true);
        setAppointment(null);

        resetReschedule();

        try {

            const response = await lookupAppointment(
                id,
                {
                    managementToken: token,
                }
            );

            setAppointment(response);

            setUncertainUpdate(false);

            setSuccess(
                "Appointment retrieved successfully."
            );

        } catch (err) {

            setError(
                getErrorMessage(
                    err,
                    "Unable to retrieve appointment. Please try again."
                )
            );

        } finally {

            setLoadingAppointment(false);
            actionLock.current = false;
        }
    }

    // 4. Retrieve available rescheduling slots

    async function loadRescheduleSlots(
        date: string
    ) {

        if (!appointment || !date) {
            return;
        }

        availabilityController.current?.abort();

        const controller = new AbortController();

        availabilityController.current = controller;

        setConfirmation(null);
        setLoadingSlots(true);
        setSlots([]);
        setSelectedSlot(null);
        setSlotError("");

        try {

            const response =
                await getRescheduleAvailability(
                    appointment.appointmentId,
                    {
                        managementToken:
                            managementToken.trim(),

                        date,
                    },
                    controller.signal
                );

            if (!controller.signal.aborted) {
                setSlots(response);
            }

        } catch (err) {

            if (
                axios.isCancel(err) ||
                controller.signal.aborted
            ) {
                return;
            }

            setSlotError(
                getErrorMessage(
                    err,
                    "Unable to retrieve available slots."
                )
            );

        } finally {

            if (!controller.signal.aborted) {
                setLoadingSlots(false);
            }
        }
    }

    // 5. Open rescheduling section

    function openReschedule() {

        if (!canModify || busy) {
            return;
        }

        setError("");
        setSuccess("");
        setConfirmation(null);

        const date = getSalonDate();

        setNewDate(date);
        setShowReschedule(true);

        void loadRescheduleSlots(date);
    }

    // 6. Handle new appointment date

    function handleDateChange(date: string) {

        setNewDate(date);
        setConfirmation(null);

        if (!date) {

            availabilityController.current?.abort();

            setSlots([]);
            setSelectedSlot(null);
            setLoadingSlots(false);

            return;
        }

        void loadRescheduleSlots(date);
    }

    // 7. Determine whether update result is uncertain

    function isUncertainError(err: unknown): boolean {

        if (!axios.isAxiosError(err)) {
            return true;
        }

        return (
            !err.response ||
            err.response.status >= 500
        );
    }

    // 8. Confirm appointment cancellation

    async function handleCancelAppointment() {

        if (
            !appointment ||
            !canModify ||
            actionLock.current ||
            confirmation !== "cancel"
        ) {
            return;
        }

        actionLock.current = true;

        setProcessing(true);
        setError("");
        setSuccess("");

        try {

            const response = await cancelAppointment(
                appointment.appointmentId,
                {
                    managementToken:
                        managementToken.trim(),
                }
            );

            setAppointment(response);

            resetReschedule();

            setSuccess(
                "Your appointment has been cancelled successfully."
            );

        } catch (err) {

            if (isUncertainError(err)) {

                setUncertainUpdate(true);

                setError(
                    "Unable to verify cancellation. " +
                    "Retrieve your appointment again before retrying."
                );

            } else {

                setError(
                    getErrorMessage(
                        err,
                        "Unable to cancel appointment."
                    )
                );
            }

        } finally {

            setProcessing(false);
            setConfirmation(null);

            actionLock.current = false;
        }
    }

    // 9. Confirm appointment rescheduling

    async function handleRescheduleAppointment() {

        if (
            !appointment ||
            !selectedSlot ||
            !canModify ||
            actionLock.current ||
            confirmation !== "reschedule"
        ) {
            return;
        }

        if (
            new Date(selectedSlot.startTime).getTime()
                <= Date.now()
        ) {

            setConfirmation(null);

            setError(
                "The selected time has passed. Choose another slot."
            );

            void loadRescheduleSlots(newDate);

            return;
        }

        actionLock.current = true;

        setProcessing(true);
        setError("");
        setSuccess("");

        try {

            const response =
                await rescheduleAppointment(
                    appointment.appointmentId,
                    {
                        managementToken:
                            managementToken.trim(),

                        startTime:
                            selectedSlot.startTime,
                    }
                );

            setAppointment(response);

            resetReschedule();

            setSuccess(
                response.message ||
                "Your appointment has been rescheduled successfully."
            );

        } catch (err) {

            if (
                axios.isAxiosError(err) &&
                err.response?.status === 409
            ) {

                setError(
                    "The selected slot or appointment is no longer available. " +
                    "Please check the latest appointment details and slots."
                );

                // Retrieve the current appointment state

                try {

                    const current = await lookupAppointment(
                        appointment.appointmentId,
                        {
                            managementToken:
                                managementToken.trim(),
                        }
                    );

                    setAppointment(current);

                    if (
                        current.status === "CONFIRMED" &&
                        new Date(current.startTime).getTime()
                            > Date.now()
                    ) {

                        await loadRescheduleSlots(newDate);

                    } else {

                        resetReschedule();
                    }

                } catch {

                    setUncertainUpdate(true);

                    setError(
                        "Unable to refresh appointment details. " +
                        "Retrieve your appointment again."
                    );
                }

            } else if (isUncertainError(err)) {

                setUncertainUpdate(true);

                setError(
                    "Unable to verify the rescheduling result. " +
                    "Retrieve your appointment again before retrying."
                );

            } else {

                setError(
                    getErrorMessage(
                        err,
                        "Unable to reschedule appointment."
                    )
                );
            }

        } finally {

            setProcessing(false);
            setConfirmation(null);

            actionLock.current = false;
        }
    }

    // 10. Clear appointment and credentials

    function resetPage() {

        if (busy) {
            return;
        }

        resetReschedule();

        setAppointment(null);
        setAppointmentId("");
        setManagementToken("");
        setShowToken(false);

        setError("");
        setSuccess("");
        setUncertainUpdate(false);
    }

    // 11. Render page

    return (

        <div className="manage-booking-page">

            <header className="manage-booking-header">

                <Link
                    to="/"
                    className="manage-back-link"
                >
                    <ArrowLeft size={18} />
                    Back to Home
                </Link>

                <h1>Manage Your Booking</h1>

                <p>
                    Retrieve, cancel or reschedule
                    your Glow Studio appointment.
                </p>

            </header>

            {/* Appointment lookup form */}

            <section className="manage-card">

                <h2>
                    <KeyRound size={22} />
                    Booking Credentials
                </h2>

                <p className="manage-muted">
                    Enter the appointment ID and private
                    management token provided during booking.
                </p>

                <form onSubmit={handleLookup}>

                    <fieldset disabled={busy}>

                        <div className="manage-form-group">

                            <label htmlFor="appointment-id">
                                Appointment ID
                            </label>

                            <input
                                id="appointment-id"
                                type="text"
                                value={appointmentId}
                                placeholder="Enter appointment ID"
                                maxLength={100}
                                autoComplete="off"
                                onChange={(event) => {

                                    resetReschedule();

                                    setAppointment(null);
                                    setError("");
                                    setSuccess("");

                                    setAppointmentId(
                                        event.target.value
                                    );
                                }}
                                required
                            />

                        </div>

                        <div className="manage-form-group">

                            <label htmlFor="management-token">
                                Private Management Token
                            </label>

                            <div className="manage-token-input">

                                <input
                                    id="management-token"
                                    type={showToken ? "text" : "password"}
                                    value={managementToken}
                                    placeholder="Enter management token"
                                    maxLength={43}
                                    autoComplete="off"
                                    spellCheck={false}
                                    onChange={(event) => {

                                        resetReschedule();

                                        setAppointment(null);
                                        setError("");
                                        setSuccess("");

                                        setManagementToken(
                                            event.target.value
                                        );
                                    }}
                                    required
                                />

                                <button
                                    type="button"
                                    className="manage-icon-button"
                                    aria-label={
                                        showToken
                                            ? "Hide token"
                                            : "Show token"
                                    }
                                    onClick={() =>
                                        setShowToken(
                                            (previous) => !previous
                                        )
                                    }
                                >
                                    {showToken
                                        ? <EyeOff size={20} />
                                        : <Eye size={20} />}
                                </button>

                            </div>

                        </div>

                        <div className="manage-actions">

                            <button
                                type="submit"
                                className="manage-primary-button"
                                disabled={busy}
                            >
                                <Search size={18} />

                                {loadingAppointment
                                    ? "Retrieving..."
                                    : "Retrieve Appointment"}
                            </button>

                            <button
                                type="button"
                                className="manage-secondary-button"
                                onClick={resetPage}
                                disabled={busy}
                            >
                                Clear
                            </button>

                        </div>

                    </fieldset>

                </form>

            </section>

            {/* Success and error messages */}

            {success && (

                <div
                    className="manage-success"
                    role="status"
                >
                    <CheckCircle2 size={20} />
                    <span>{success}</span>
                </div>
            )}

            {error && (

                <div
                    className="manage-error"
                    role="alert"
                >
                    <AlertCircle size={20} />
                    <span>{error}</span>
                </div>
            )}

            {/* Appointment details */}

            {appointment && (

                <section className="manage-card">

                    <div className="manage-details-header">

                        <h2>Appointment Details</h2>

                        <span
                            className={
                                `manage-status ${
                                    appointment.status.toLowerCase()
                                }`
                            }
                        >
                            {appointment.status.replaceAll("_", " ")}
                        </span>

                    </div>

                    <div className="manage-details">

                        <div className="manage-detail-row">
                            <span>Appointment ID</span>
                            <strong>
                                {appointment.appointmentId}
                            </strong>
                        </div>

                        <div className="manage-detail-row">
                            <span>Customer</span>
                            <strong>
                                {appointment.customerName}
                            </strong>
                        </div>

                        <div className="manage-detail-row">
                            <span>Service</span>
                            <strong>
                                {appointment.serviceName}
                            </strong>
                        </div>

                        <div className="manage-detail-row">
                            <span>Stylist</span>
                            <strong>
                                {appointment.stylistName}
                            </strong>
                        </div>

                        <div className="manage-detail-row">
                            <span>Date</span>
                            <strong>
                                {formatAppointmentDate(
                                    appointment.startTime
                                )}
                            </strong>
                        </div>

                        <div className="manage-detail-row">
                            <span>Time (IST)</span>
                            <strong>
                                {formatAppointmentTime(
                                    appointment.startTime
                                )}
                                {" - "}
                                {formatAppointmentTime(
                                    appointment.endTime
                                )}
                            </strong>
                        </div>

                        <div className="manage-detail-row">
                            <span>Duration</span>
                            <strong>
                                {appointment.durationMinutes}
                                {" minutes"}
                            </strong>
                        </div>

                        <div className="manage-detail-row">
                            <span>Price</span>
                            <strong>
                                {formatPrice(
                                    appointment.price
                                )}
                            </strong>
                        </div>

                    </div>

                    {canModify ? (

                        <div className="manage-actions">

                            <button
                                type="button"
                                className="manage-primary-button"
                                disabled={busy}
                                onClick={openReschedule}
                            >
                                <CalendarClock size={18} />
                                Reschedule Appointment
                            </button>

                            <button
                                type="button"
                                className="manage-danger-button"
                                disabled={busy}
                                onClick={() => {

                                    resetReschedule();

                                    setError("");
                                    setSuccess("");

                                    setConfirmation("cancel");
                                }}
                            >
                                <CalendarX size={18} />
                                Cancel Appointment
                            </button>

                        </div>

                    ) : (

                        <p className="manage-muted">

                            {uncertainUpdate
                                ? "Retrieve your appointment again to verify its current status."
                                : "This appointment can no longer be modified."}

                        </p>
                    )}

                </section>
            )}

            {/* Rescheduling section */}

            {appointment && showReschedule && canModify && (

                <section className="manage-card">

                    <h2>
                        <CalendarClock size={22} />
                        Reschedule Appointment
                    </h2>

                    <p className="manage-muted">
                        Your service, stylist, duration and price
                        will remain unchanged. Select a new date
                        and time.
                    </p>

                    <div className="manage-form-group">

                        <label htmlFor="new-date">
                            New Appointment Date
                        </label>

                        <input
                            id="new-date"
                            type="date"
                            value={newDate}
                            min={getSalonDate()}
                            max={getSalonDate(60)}
                            disabled={busy}
                            onChange={(event) =>
                                handleDateChange(
                                    event.target.value
                                )
                            }
                        />

                    </div>

                    <div className="manage-slot-heading">

                        <h3>Available Times (IST)</h3>

                        <button
                            type="button"
                            className="manage-secondary-button"
                            disabled={
                                busy ||
                                loadingSlots ||
                                !newDate
                            }
                            onClick={() =>
                                void loadRescheduleSlots(newDate)
                            }
                        >
                            <RefreshCw size={16} />
                            Refresh
                        </button>

                    </div>

                    {loadingSlots && (

                        <p className="manage-muted">
                            Checking availability...
                        </p>
                    )}

                    {slotError && (

                        <div className="manage-error">
                            {slotError}
                        </div>
                    )}

                    {!loadingSlots &&
                        !slotError &&
                        newDate &&
                        slots.length === 0 && (

                        <p className="manage-muted">
                            No available slots.
                            Please choose another date.
                        </p>
                    )}

                    <div className="manage-time-slots">

                        {slots.map((slot) => {

                            const isCurrent =
                                new Date(slot.startTime).getTime() ===
                                new Date(appointment.startTime).getTime();

                            return (

                                <button
                                    type="button"
                                    key={slot.startTime}
                                    disabled={
                                        busy ||
                                        loadingSlots ||
                                        isCurrent
                                    }
                                    aria-pressed={
                                        selectedSlot?.startTime ===
                                        slot.startTime
                                    }
                                    className={
                                        `manage-time-slot ${
                                            selectedSlot?.startTime ===
                                            slot.startTime
                                                ? "selected"
                                                : ""
                                        }`
                                    }
                                    onClick={() => {

                                        setSelectedSlot(slot);
                                        setConfirmation(null);
                                        setError("");
                                    }}
                                >

                                    {slot.localStartTime}

                                    {isCurrent && " (Current)"}

                                </button>
                            );
                        })}

                    </div>

                    {selectedSlot && (

                        <div className="manage-notice">

                            <strong>Selected new appointment</strong>

                            <p>
                                {formatAppointmentDate(
                                    selectedSlot.startTime
                                )}
                                {" | "}
                                {selectedSlot.localStartTime}
                                {" - "}
                                {selectedSlot.localEndTime}
                                {" IST"}
                            </p>

                        </div>
                    )}

                    <div className="manage-actions">

                        <button
                            type="button"
                            className="manage-primary-button"
                            disabled={
                                !selectedSlot ||
                                loadingSlots ||
                                busy
                            }
                            onClick={() =>
                                setConfirmation("reschedule")
                            }
                        >
                            Review Rescheduling
                        </button>

                        <button
                            type="button"
                            className="manage-secondary-button"
                            disabled={busy}
                            onClick={resetReschedule}
                        >
                            Go Back
                        </button>

                    </div>

                </section>
            )}

            {/* Explicit confirmation section */}

            {appointment && confirmation && canModify && (

                <section className="manage-card manage-confirmation">

                    <h2>

                        {confirmation === "cancel"
                            ? "Confirm Cancellation"
                            : "Confirm Rescheduling"}

                    </h2>

                    {confirmation === "cancel" ? (

                        <p>
                            Are you sure you want to cancel
                            your {appointment.serviceName}
                            {" "}appointment with
                            {" "}{appointment.stylistName}?

                            Your reserved time will be
                            released after cancellation.
                        </p>

                    ) : (

                        <>

                            <p>
                                Confirm that you want to change
                                your appointment to the following time.
                            </p>

                            {selectedSlot && (

                                <div className="manage-notice">

                                    <p>
                                        <strong>New Date: </strong>

                                        {formatAppointmentDate(
                                            selectedSlot.startTime
                                        )}
                                    </p>

                                    <p>
                                        <strong>New Time: </strong>

                                        {selectedSlot.localStartTime}
                                        {" - "}
                                        {selectedSlot.localEndTime}
                                        {" IST"}
                                    </p>

                                </div>
                            )}

                        </>
                    )}

                    <div className="manage-actions">

                        <button
                            type="button"
                            disabled={busy}
                            className={
                                confirmation === "cancel"
                                    ? "manage-danger-button"
                                    : "manage-primary-button"
                            }
                            onClick={() => {

                                if (confirmation === "cancel") {

                                    void handleCancelAppointment();

                                } else {

                                    void handleRescheduleAppointment();
                                }
                            }}
                        >

                            {processing
                                ? "Processing..."
                                : confirmation === "cancel"
                                    ? "Yes, Cancel Appointment"
                                    : "Yes, Reschedule Appointment"}

                        </button>

                        <button
                            type="button"
                            className="manage-secondary-button"
                            disabled={busy}
                            onClick={() =>
                                setConfirmation(null)
                            }
                        >
                            Keep Current Appointment
                        </button>

                    </div>

                </section>
            )}

        </div>
    );
}