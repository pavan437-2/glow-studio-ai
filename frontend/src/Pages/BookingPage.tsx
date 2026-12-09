import { useEffect, useState } from "react";
import type { SubmitEvent } from "react";
import { Link } from "react-router-dom";
import axios from "axios";

import {
    Scissors,
    CalendarDays,
    Clock,
    UserRound,
    CheckCircle2,
    AlertCircle,
    RefreshCw,
    Copy,
    KeyRound,
} from "lucide-react";

import type { SalonService } from "../types/service";
import type { Stylist } from "../types/stylist";

import type {
    AvailableSlot,
    AvailabilityResponse,
} from "../types/availability";

import type {
    BookingRequest,
    BookingResponse,
    BookingConflictResponse,
} from "../types/appointment";

import { getActiveServices } from "../services/salonService";
import { getEligibleStylists } from "../services/stylistService";
import { getAvailability } from "../services/availabilityService";
import { createAppointment } from "../services/appointmentService";

import {
    getSalonDate,
    formatAppointmentDate,
    formatAppointmentTime,
    formatPrice,
} from "../utils/dateTime";

import "./BookingPage.css";

const initialCustomer = {
    name: "",
    phone: "",
    email: "",
    notes: "",
};

export default function BookingPage() {

    // Service and stylist data

    const [services, setServices] =
        useState<SalonService[]>([]);

    const [stylists, setStylists] =
        useState<Stylist[]>([]);

    // Selected service, stylist and date

    const [serviceId, setServiceId] = useState("");
    const [stylistId, setStylistId] = useState("");
    const [date, setDate] = useState(getSalonDate());

    // Availability and selected slot

    const [availability, setAvailability] =
        useState<AvailabilityResponse | null>(null);

    const [selectedSlot, setSelectedSlot] =
        useState<AvailableSlot | null>(null);

    // Customer information

    const [customer, setCustomer] =
        useState(initialCustomer);

    // Loading states

    const [loadingServices, setLoadingServices] =
        useState(true);

    const [loadingStylists, setLoadingStylists] =
        useState(false);

    const [loadingSlots, setLoadingSlots] =
        useState(false);

    const [submitting, setSubmitting] =
        useState(false);

    // Error states

    const [error, setError] = useState("");
    const [serviceError, setServiceError] = useState("");
    const [stylistError, setStylistError] = useState("");
    const [slotError, setSlotError] = useState("");

    // Booking confirmation

    const [booking, setBooking] =
        useState<BookingResponse | null>(null);

    const [uncertainBooking, setUncertainBooking] =
        useState(false);

    // Refresh controls

    const [refreshKey, setRefreshKey] = useState(0);

    const [serviceRefreshKey, setServiceRefreshKey] =
        useState(0);

    const [stylistRefreshKey, setStylistRefreshKey] =
        useState(0);

    // Copy credentials state

    const [credentialsCopied, setCredentialsCopied] =
        useState(false);

    // Find selected service and stylist

    const selectedService = services.find(
        (service) => service.id === serviceId
    );

    const selectedStylist = stylists.find(
        (stylist) => stylist.id === stylistId
    );

    // 1. Load active salon services

    useEffect(() => {

        let cancelled = false;

        async function loadServices() {

            setLoadingServices(true);
            setServiceError("");

            try {

                const data = await getActiveServices();

                if (!cancelled) {
                    setServices(data);
                }

            } catch {

                if (!cancelled) {
                    setServiceError(
                        "Unable to load salon services."
                    );
                }

            } finally {

                if (!cancelled) {
                    setLoadingServices(false);
                }
            }
        }

        void loadServices();

        return () => {
            cancelled = true;
        };

    }, [serviceRefreshKey]);

    // 2. Load eligible stylists when service changes

    useEffect(() => {

        if (!serviceId) {
            return;
        }

        const controller = new AbortController();

        async function loadStylists() {

            setLoadingStylists(true);
            setStylistError("");

            try {

                const data = await getEligibleStylists(
                    serviceId,
                    controller.signal
                );

                if (!controller.signal.aborted) {
                    setStylists(data);
                }

            } catch (err) {

                if (
                    axios.isCancel(err) ||
                    controller.signal.aborted
                ) {
                    return;
                }

                setStylistError(
                    "Unable to load eligible stylists."
                );

            } finally {

                if (!controller.signal.aborted) {
                    setLoadingStylists(false);
                }
            }
        }

        void loadStylists();

        return () => {
            controller.abort();
        };

    }, [serviceId, stylistRefreshKey]);

    // 3. Load available appointment slots

    useEffect(() => {

        if (!serviceId || !stylistId || !date) {
            return;
        }

        const controller = new AbortController();

        async function loadAvailability() {

            setLoadingSlots(true);
            setSlotError("");
            setAvailability(null);
            setSelectedSlot(null);

            try {

                const data = await getAvailability(
                    serviceId,
                    stylistId,
                    date,
                    controller.signal
                );

                if (!controller.signal.aborted) {
                    setAvailability(data);
                }

            } catch (err) {

                if (
                    axios.isCancel(err) ||
                    controller.signal.aborted
                ) {
                    return;
                }

                setSlotError(
                    "Unable to retrieve available slots."
                );

            } finally {

                if (!controller.signal.aborted) {
                    setLoadingSlots(false);
                }
            }
        }

        void loadAvailability();

        return () => {
            controller.abort();
        };

    }, [
        serviceId,
        stylistId,
        date,
        refreshKey,
    ]);

    // 4. Handle service selection

    function handleServiceChange(id: string) {

        if (id === serviceId) {
            return;
        }

        setServiceId(id);
        setStylistId("");
        setStylists([]);

        setLoadingStylists(true);
        setLoadingSlots(false);

        setAvailability(null);
        setSelectedSlot(null);

        setError("");
        setStylistError("");
        setSlotError("");
    }

    // 5. Handle stylist selection

    function handleStylistChange(id: string) {

        if (id === stylistId) {
            return;
        }

        setStylistId(id);
        setAvailability(null);
        setSelectedSlot(null);
        setLoadingSlots(Boolean(date));

        setError("");
        setSlotError("");
    }

    // 6. Handle date selection

    function handleDateChange(value: string) {

        if (value === date) {
            return;
        }

        setDate(value);
        setAvailability(null);
        setSelectedSlot(null);

        setLoadingSlots(
            Boolean(serviceId && stylistId && value)
        );

        setError("");
        setSlotError("");
    }

    // 7. Refresh available slots

    function refreshAvailability() {

        setSelectedSlot(null);
        setAvailability(null);

        setLoadingSlots(
            Boolean(serviceId && stylistId && date)
        );

        setError("");
        setSlotError("");

        setRefreshKey((previous) => previous + 1);
    }

    // 8. Submit appointment booking
    // Updated to use SubmitEvent instead of FormEvent

    async function handleSubmit(
        event: SubmitEvent<HTMLFormElement>
    ) {

        event.preventDefault();

        if (submitting || uncertainBooking) {
            return;
        }

        setError("");

        // Validate service selection

        if (!serviceId) {
            setError("Please select a service.");
            return;
        }

        // Validate stylist selection

        if (!stylistId) {
            setError("Please select a stylist.");
            return;
        }

        // Validate appointment time

        if (!selectedSlot) {
            setError(
                "Please select an available appointment time."
            );
            return;
        }

        // Validate customer name

        if (!customer.name.trim()) {
            setError("Please enter your name.");
            return;
        }

        // Validate customer phone number

        const phone = customer.phone.trim();

        if (!/^\+?[0-9]{10,15}$/.test(phone)) {
            setError(
                "Please enter a valid phone number."
            );
            return;
        }

        // Check whether selected time has passed

        if (
            new Date(selectedSlot.startTime).getTime()
            <= Date.now()
        ) {

            refreshAvailability();

            setError(
                "The selected time has passed. " +
                "Please select another slot."
            );

            return;
        }

        // Prepare booking request

        const request: BookingRequest = {
            customerName: customer.name.trim(),
            customerPhone: phone,
            customerEmail:
                customer.email.trim() || undefined,
            serviceId,
            stylistId,
            startTime: selectedSlot.startTime,
            notes:
                customer.notes.trim() || undefined,
        };

        setSubmitting(true);

        try {

            const response =
                await createAppointment(request);

            setBooking(response);
            setCredentialsCopied(false);
            setUncertainBooking(false);

            window.scrollTo({
                top: 0,
                behavior: "smooth",
            });

        } catch (err) {

            if (axios.isAxiosError(err)) {

                // Handle concurrent booking conflict

                if (err.response?.status === 409) {

                    const conflict =
                        err.response.data as BookingConflictResponse;

                    setSelectedSlot(null);

                    if (
                        conflict?.code === "SLOT_UNAVAILABLE" &&
                        conflict.serviceId === serviceId &&
                        conflict.stylistId === stylistId &&
                        conflict.date === date &&
                        Array.isArray(conflict.availableSlots)
                    ) {

                        setAvailability((previous) => {

                            if (!previous) {
                                return previous;
                            }

                            return {
                                ...previous,

                                slots: conflict.availableSlots,

                                message:
                                    conflict.availableSlots.length > 0
                                        ? "Available slots refreshed."
                                        : "No available slots remaining.",
                            };
                        });

                    } else {

                        setRefreshKey(
                            (previous) => previous + 1
                        );
                    }

                    setError(
                        "Someone may have booked this slot. " +
                        "Please select another available time."
                    );

                } else if (
                    !err.response ||
                    err.response.status >= 500
                ) {

                    // Booking may have succeeded even if
                    // the response was not received.

                    setUncertainBooking(true);

                    setError(
                        "We could not verify your booking result. " +
                        "Please contact the salon before trying again."
                    );

                } else {

                    setError(
                        err.response.data?.message ||
                        err.response.data?.detail ||
                        "Unable to create appointment. " +
                        "Please check your details."
                    );
                }

            } else {

                setUncertainBooking(true);

                setError(
                    "An unexpected error occurred. " +
                    "Please verify your booking with the salon."
                );
            }

        } finally {

            setSubmitting(false);
        }
    }

    // 9. Copy appointment management credentials

    async function copyBookingCredentials() {

        if (!booking?.managementToken) {

            window.alert(
                "Management token is unavailable."
            );

            return;
        }

        try {

            await navigator.clipboard.writeText(
                `Appointment ID: ${booking.appointmentId}\n` +
                `Management Token: ${booking.managementToken}`
            );

            setCredentialsCopied(true);

        } catch {

            window.alert(
                "Unable to copy. Please save the credentials manually."
            );
        }
    }

    // 10. Reset page for a new appointment

    function startNewBooking() {

        setBooking(null);

        setServiceId("");
        setStylistId("");
        setStylists([]);

        setDate(getSalonDate());

        setAvailability(null);
        setSelectedSlot(null);

        setCustomer(initialCustomer);

        setLoadingStylists(false);
        setLoadingSlots(false);

        setError("");
        setStylistError("");
        setSlotError("");

        setUncertainBooking(false);
        setCredentialsCopied(false);

        setServiceRefreshKey(
            (previous) => previous + 1
        );

        window.scrollTo({
            top: 0,
            behavior: "smooth",
        });
    }

    // 11. Booking confirmation screen

    if (booking) {

        return (

            <div className="booking-page">

                <div className="booking-confirmation">

                    <div className="confirmation-icon">
                        <CheckCircle2 size={64} />
                    </div>

                    <h1>Booking Confirmed!</h1>

                    <p>
                        Thank you, {booking.customerName}.
                        Your appointment has been
                        successfully booked.
                    </p>

                    {/* Appointment reference */}

                    <div className="booking-reference">

                        <span>Appointment reference</span>

                        <strong
                            style={{
                                overflowWrap: "anywhere",
                            }}
                        >
                            {booking.appointmentId}
                        </strong>

                    </div>

                    {/* Private management token */}

                    <div className="booking-reference">

                        <span>
                            <KeyRound size={16} />
                            {" "}Private management token
                        </span>

                        <strong
                            style={{
                                overflowWrap: "anywhere",
                                userSelect: "all",
                            }}
                        >
                            {booking.managementToken ||
                                "Management token unavailable"}
                        </strong>

                        <button
                            type="button"
                            className="booking-secondary-button"
                            onClick={copyBookingCredentials}
                            disabled={!booking.managementToken}
                        >

                            {credentialsCopied ? (

                                <>
                                    <CheckCircle2 size={16} />
                                    {" "}Credentials Copied
                                </>

                            ) : (

                                <>
                                    <Copy size={16} />
                                    {" "}Copy Booking Credentials
                                </>

                            )}

                        </button>

                        {credentialsCopied && (

                            <p
                                className="booking-muted"
                                role="status"
                            >
                                Booking credentials copied
                                successfully.
                            </p>

                        )}

                    </div>

                    {/* Appointment details */}

                    <div className="confirmation-details">

                        <div className="summary-row">

                            <span>Service</span>

                            <strong>
                                {booking.serviceName}
                            </strong>

                        </div>

                        <div className="summary-row">

                            <span>Stylist</span>

                            <strong>
                                {booking.stylistName}
                            </strong>

                        </div>

                        <div className="summary-row">

                            <span>Date</span>

                            <strong>
                                {formatAppointmentDate(
                                    booking.startTime
                                )}
                            </strong>

                        </div>

                        <div className="summary-row">

                            <span>Time (IST)</span>

                            <strong>
                                {formatAppointmentTime(
                                    booking.startTime
                                )}

                                {" - "}

                                {formatAppointmentTime(
                                    booking.endTime
                                )}
                            </strong>

                        </div>

                        <div className="summary-row">

                            <span>Duration</span>

                            <strong>
                                {booking.durationMinutes}
                                {" minutes"}
                            </strong>

                        </div>

                        <div className="summary-row">

                            <span>Price</span>

                            <strong>
                                {formatPrice(booking.price)}
                            </strong>

                        </div>

                        <div className="summary-row">

                            <span>Status</span>

                            <strong className="confirmed-status">
                                {booking.status}
                            </strong>

                        </div>

                    </div>

                    {/* Management credentials instructions */}

                    <div className="booking-notice">

                        <KeyRound size={20} />

                        <p>
                            Save your appointment ID and
                            private management token.

                            You will need both to cancel
                            or reschedule your appointment.

                            Keep your management token private.
                        </p>

                    </div>

                    {!booking.managementToken && (

                        <div className="booking-error">

                            <AlertCircle size={18} />

                            <span>
                                Your booking was confirmed,
                                but the management token
                                was not returned. Please
                                contact the salon.
                            </span>

                        </div>

                    )}

                    <button
                        type="button"
                        className="booking-primary-button"
                        onClick={startNewBooking}
                    >
                        Book Another Appointment
                    </button>
                    
                    <Link
    to="/manage-booking"
    className="booking-secondary-button"
    style={{
        display: "inline-flex",
        justifyContent: "center",
        textDecoration: "none",
        marginTop: "12px",
    }}
>
    Manage Your Booking
</Link>
                </div>

            </div>
        );
    }

    // 12. Main booking page

    return (

        <div className="booking-page">

            <header className="booking-header">

                <h1>Book an Appointment</h1>

                <p>
                    Choose your preferred service,
                    stylist and available time at
                    Glow Studio.
                </p>

            </header>

            <form onSubmit={handleSubmit}>

                <fieldset
                    className="booking-fieldset"
                    disabled={submitting || uncertainBooking}
                >

                    <div className="booking-layout">

                        <div className="booking-main">

                            {/* Step 1: Select service */}

                            <section className="booking-card">

                                <h2>
                                    <Scissors size={22} />
                                    {" "}1. Select a Service
                                </h2>

                                {loadingServices && (

                                    <p className="booking-muted">
                                        Loading services...
                                    </p>

                                )}

                                {serviceError && (

                                    <div className="booking-error">

                                        <p>{serviceError}</p>

                                        <button
                                            type="button"
                                            className="booking-secondary-button"
                                            onClick={() =>
                                                setServiceRefreshKey(
                                                    (previous) =>
                                                        previous + 1
                                                )
                                            }
                                        >
                                            Retry
                                        </button>

                                    </div>

                                )}

                                {!loadingServices &&
                                    !serviceError &&
                                    services.length === 0 && (

                                    <p className="booking-muted">
                                        No active services
                                        are available.
                                    </p>

                                )}

                                <div className="service-options">

                                    {services.map((service) => (

                                        <button
                                            type="button"
                                            key={service.id}
                                            className={
                                                `service-option ${
                                                    serviceId === service.id
                                                        ? "selected"
                                                        : ""
                                                }`
                                            }
                                            aria-pressed={
                                                serviceId === service.id
                                            }
                                            onClick={() =>
                                                handleServiceChange(
                                                    service.id
                                                )
                                            }
                                        >

                                            <strong>
                                                {service.name}
                                            </strong>

                                            {service.description && (

                                                <p>
                                                    {service.description}
                                                </p>

                                            )}

                                            <span>
                                                {service.durationMinutes}
                                                {" minutes"}
                                            </span>

                                            <strong>
                                                {formatPrice(
                                                    service.price
                                                )}
                                            </strong>

                                        </button>

                                    ))}

                                </div>

                            </section>

                            {/* Step 2: Select stylist */}

                            <section className="booking-card">

                                <h2>
                                    <UserRound size={22} />
                                    {" "}2. Select a Stylist
                                </h2>

                                {!serviceId && (

                                    <p className="booking-muted">
                                        Select a service first.
                                    </p>

                                )}

                                {loadingStylists && (

                                    <p className="booking-muted">
                                        Loading eligible stylists...
                                    </p>

                                )}

                                {stylistError && (

                                    <div className="booking-error">

                                        <p>{stylistError}</p>

                                        <button
                                            type="button"
                                            className="booking-secondary-button"
                                            onClick={() =>
                                                setStylistRefreshKey(
                                                    (previous) =>
                                                        previous + 1
                                                )
                                            }
                                        >
                                            Retry
                                        </button>

                                    </div>

                                )}

                                {serviceId &&
                                    !loadingStylists &&
                                    !stylistError &&
                                    stylists.length === 0 && (

                                    <p className="booking-muted">
                                        No stylists are available
                                        for the selected service.
                                    </p>

                                )}

                                <div className="stylist-options">

                                    {stylists.map((stylist) => (

                                        <button
                                            type="button"
                                            key={stylist.id}
                                            className={
                                                `stylist-option ${
                                                    stylistId === stylist.id
                                                        ? "selected"
                                                        : ""
                                                }`
                                            }
                                            aria-pressed={
                                                stylistId === stylist.id
                                            }
                                            onClick={() =>
                                                handleStylistChange(
                                                    stylist.id
                                                )
                                            }
                                        >

                                            <div className="stylist-avatar">

                                                {stylist.name
                                                    .charAt(0)
                                                    .toUpperCase()}

                                            </div>

                                            <strong>
                                                {stylist.name}
                                            </strong>

                                        </button>

                                    ))}

                                </div>

                            </section>

                            {/* Step 3: Select date and time */}

                            <section className="booking-card">

                                <h2>
                                    <CalendarDays size={22} />
                                    {" "}3. Select Date and Time
                                </h2>

                                <div className="booking-form-group">

                                    <label htmlFor="booking-date">
                                        Appointment Date
                                    </label>

                                    <input
                                        id="booking-date"
                                        type="date"
                                        value={date}
                                        min={getSalonDate()}
                                        max={getSalonDate(60)}
                                        onChange={(event) =>
                                            handleDateChange(
                                                event.target.value
                                            )
                                        }
                                        disabled={!stylistId}
                                        required
                                    />

                                </div>

                                {!stylistId && (

                                    <p className="booking-muted">
                                        Select a stylist to view
                                        available appointment times.
                                    </p>

                                )}

                                {loadingSlots && (

                                    <p className="booking-muted">
                                        Checking availability...
                                    </p>

                                )}

                                {slotError && (

                                    <div className="booking-error">

                                        <p>{slotError}</p>

                                        <button
                                            type="button"
                                            className="booking-secondary-button"
                                            onClick={refreshAvailability}
                                        >
                                            Retry
                                        </button>

                                    </div>

                                )}

                                {availability &&
                                    !loadingSlots && (

                                    <>

                                        <div className="slot-heading">

                                            <h3>
                                                <Clock size={18} />
                                                {" "}Available Times (IST)
                                            </h3>

                                            <button
                                                type="button"
                                                className="booking-secondary-button"
                                                onClick={refreshAvailability}
                                            >
                                                <RefreshCw size={16} />
                                                {" "}Refresh
                                            </button>

                                        </div>

                                        {availability.slots.length === 0 ? (

                                            <div className="booking-notice">

                                                {availability.message ||
                                                    "No available slots. Please choose another date."}

                                            </div>

                                        ) : (

                                            <div className="time-slots">

                                                {availability.slots.map(
                                                    (slot) => (

                                                    <button
                                                        type="button"
                                                        key={slot.startTime}
                                                        className={
                                                            `time-slot ${
                                                                selectedSlot?.startTime ===
                                                                slot.startTime
                                                                    ? "selected"
                                                                    : ""
                                                            }`
                                                        }
                                                        aria-pressed={
                                                            selectedSlot?.startTime ===
                                                            slot.startTime
                                                        }
                                                        onClick={() => {
                                                            setSelectedSlot(slot);
                                                            setError("");
                                                        }}
                                                    >

                                                        {slot.localStartTime}

                                                    </button>

                                                ))}

                                            </div>

                                        )}

                                        {selectedSlot && (

                                            <p className="selected-time">

                                                Selected time:{" "}

                                                {selectedSlot.localStartTime}

                                                {" - "}

                                                {selectedSlot.localEndTime}

                                                {" IST"}

                                            </p>

                                        )}

                                    </>

                                )}

                            </section>

                            {/* Step 4: Customer information */}

                            <section className="booking-card">

                                <h2>
                                    <UserRound size={22} />
                                    {" "}4. Your Details
                                </h2>

                                <div className="booking-form-group">

                                    <label htmlFor="customer-name">
                                        Full Name *
                                    </label>

                                    <input
                                        id="customer-name"
                                        type="text"
                                        placeholder="Enter your full name"
                                        value={customer.name}
                                        maxLength={100}
                                        autoComplete="name"
                                        onChange={(event) =>
                                            setCustomer((previous) => ({
                                                ...previous,
                                                name: event.target.value,
                                            }))
                                        }
                                        required
                                    />

                                </div>

                                <div className="booking-form-group">

                                    <label htmlFor="customer-phone">
                                        Phone Number *
                                    </label>

                                    <input
                                        id="customer-phone"
                                        type="tel"
                                        placeholder="Enter your phone number"
                                        value={customer.phone}
                                        maxLength={16}
                                        autoComplete="tel"
                                        onChange={(event) =>
                                            setCustomer((previous) => ({
                                                ...previous,
                                                phone: event.target.value,
                                            }))
                                        }
                                        required
                                    />

                                </div>

                                <div className="booking-form-group">

                                    <label htmlFor="customer-email">
                                        Email Address (Optional)
                                    </label>

                                    <input
                                        id="customer-email"
                                        type="email"
                                        placeholder="Enter your email address"
                                        value={customer.email}
                                        maxLength={150}
                                        autoComplete="email"
                                        onChange={(event) =>
                                            setCustomer((previous) => ({
                                                ...previous,
                                                email: event.target.value,
                                            }))
                                        }
                                    />

                                </div>

                                <div className="booking-form-group">

                                    <label htmlFor="customer-notes">
                                        Additional Notes (Optional)
                                    </label>

                                    <textarea
                                        id="customer-notes"
                                        placeholder="Any special requests?"
                                        rows={4}
                                        maxLength={500}
                                        value={customer.notes}
                                        onChange={(event) =>
                                            setCustomer((previous) => ({
                                                ...previous,
                                                notes: event.target.value,
                                            }))
                                        }
                                    />

                                </div>

                            </section>

                        </div>

                        {/* Booking summary */}

                        <aside className="booking-summary">

                            <h2>Booking Summary</h2>

                            <div className="summary-row">

                                <span>Service</span>

                                <strong>
                                    {selectedService?.name ||
                                        "Not selected"}
                                </strong>

                            </div>

                            <div className="summary-row">

                                <span>Stylist</span>

                                <strong>
                                    {selectedStylist?.name ||
                                        "Not selected"}
                                </strong>

                            </div>

                            <div className="summary-row">

                                <span>Date</span>

                                <strong>
                                    {date || "Not selected"}
                                </strong>

                            </div>

                            <div className="summary-row">

                                <span>Time (IST)</span>

                                <strong>
                                    {selectedSlot
                                        ? `${selectedSlot.localStartTime} - ${selectedSlot.localEndTime}`
                                        : "Not selected"}
                                </strong>

                            </div>

                            <div className="summary-row">

                                <span>Duration</span>

                                <strong>
                                    {selectedService
                                        ? `${
                                            availability?.durationMinutes ??
                                            selectedService.durationMinutes
                                        } minutes`
                                        : "Not selected"}
                                </strong>

                            </div>

                            <div className="summary-total">

                                <span>Total Price</span>

                                <strong>
                                    {selectedService
                                        ? formatPrice(
                                            availability?.price ??
                                            selectedService.price
                                        )
                                        : formatPrice(0)}
                                </strong>

                            </div>

                            {error && (

                                <div
                                    className="booking-error"
                                    role="alert"
                                >

                                    <AlertCircle size={18} />

                                    <span>{error}</span>

                                </div>

                            )}

                            {uncertainBooking && (

                                <div className="booking-notice">

                                    Please contact the salon
                                    to verify whether your
                                    appointment was created
                                    before booking again.

                                </div>

                            )}

                            <button
                                type="submit"
                                className="booking-primary-button"
                                disabled={
                                    submitting ||
                                    uncertainBooking ||
                                    loadingSlots ||
                                    !serviceId ||
                                    !stylistId ||
                                    !selectedSlot
                                }
                            >

                                {submitting
                                    ? "Confirming Appointment..."
                                    : "Confirm Appointment"}

                            </button>

                            <p className="booking-muted">

                                Your appointment is confirmed
                                only after the backend
                                successfully reserves your
                                selected time.

                            </p>

                        </aside>

                    </div>

                </fieldset>

            </form>

        </div>
    );
}