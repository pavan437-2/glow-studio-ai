import { useEffect, useState } from "react";

import type { FormEvent } from "react";

import axios from "axios";

import {
    Scissors,
    CalendarDays,
    Clock,
    UserRound,
    CheckCircle2,
    AlertCircle,
    RefreshCw
} from "lucide-react";

import type {
    SalonService
} from "../types/service";

import type {
    Stylist
} from "../types/stylist";

import type {
    AvailableSlot,
    AvailabilityResponse
} from "../types/availability";

import type {
    BookingResponse,
    BookingConflictResponse
} from "../types/appointment";

import {
    getActiveServices
} from "../services/salonService";

import {
    getEligibleStylists
} from "../services/stylistService";

import {
    getAvailability
} from "../services/availabilityService";

import {
    createAppointment
} from "../services/appointmentService";

import {
    getSalonDate,
    formatAppointmentDate,
    formatAppointmentTime,
    formatPrice
} from "../utils/dateTime";

import "./BookingPage.css";

const initialCustomer = {
    name: "",
    phone: "",
    email: "",
    notes: ""
};

function getErrorMessage(error: unknown): string {

    if (axios.isAxiosError(error)) {

        if (!error.response) {

            return "Unable to connect to the server.";
        }

        const data = error.response.data;

        if (typeof data?.message === "string") {

            return data.message;
        }

        if (error.response.status === 400) {

            return "Please check the booking details.";
        }

        if (error.response.status === 404) {

            return "The selected service or stylist was not found.";
        }
    }

    return "Something went wrong. Please try again.";
}

export default function BookingPage() {

    // Services and stylists

    const [services, setServices] =
        useState<SalonService[]>([]);

    const [stylists, setStylists] =
        useState<Stylist[]>([]);

    const [serviceId, setServiceId] =
        useState("");

    const [stylistId, setStylistId] =
        useState("");

    // Date and availability

    const [date, setDate] =
        useState(getSalonDate());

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

    // Error and confirmation states

    const [error, setError] =
        useState("");

    const [serviceError, setServiceError] =
        useState("");

    const [stylistError, setStylistError] =
        useState("");

    const [slotError, setSlotError] =
        useState("");

    const [booking, setBooking] =
        useState<BookingResponse | null>(null);

    const [refreshKey, setRefreshKey] =
        useState(0);

    const [serviceRefreshKey, setServiceRefreshKey] =
        useState(0);

    const [stylistRefreshKey, setStylistRefreshKey] =
        useState(0);

    const [uncertainBooking, setUncertainBooking] =
        useState(false);

    const selectedService = services.find(
        service => service.id === serviceId
    );

    const selectedStylist = stylists.find(
        stylist => stylist.id === stylistId
    );

    // 1. Load active services

    useEffect(() => {

        let cancelled = false;

        getActiveServices()
            .then(data => {

                if (!cancelled) {

                    setServices(data);
                }
            })
            .catch(error => {

                if (!cancelled) {

                    setServiceError(
                        getErrorMessage(error)
                    );
                }
            })
            .finally(() => {

                if (!cancelled) {

                    setLoadingServices(false);
                }
            });

        return () => {

            cancelled = true;
        };

    }, [serviceRefreshKey]);

    // 2. Load eligible stylists

    useEffect(() => {

        if (!serviceId) {

            return;
        }

        const controller =
            new AbortController();

        getEligibleStylists(
            serviceId,
            controller.signal
        )
            .then(data => {

                if (!controller.signal.aborted) {

                    setStylists(data);
                }
            })
            .catch(error => {

                if (!controller.signal.aborted) {

                    setStylistError(
                        getErrorMessage(error)
                    );
                }
            })
            .finally(() => {

                if (!controller.signal.aborted) {

                    setLoadingStylists(false);
                }
            });

        return () => {

            controller.abort();
        };

    }, [serviceId, stylistRefreshKey]);

    // 3. Load available slots

    useEffect(() => {

        if (!serviceId || !stylistId || !date) {

            return;
        }

        const controller =
            new AbortController();

        getAvailability(
            serviceId,
            stylistId,
            date,
            controller.signal
        )
            .then(data => {

                if (!controller.signal.aborted) {

                    setAvailability(data);
                }
            })
            .catch(error => {

                if (!controller.signal.aborted) {

                    setSlotError(
                        getErrorMessage(error)
                    );
                }
            })
            .finally(() => {

                if (!controller.signal.aborted) {

                    setLoadingSlots(false);
                }
            });

        return () => {

            controller.abort();
        };

    }, [serviceId, stylistId, date, refreshKey]);

    // Handle service selection

    function handleServiceChange(id: string) {

        if (id === serviceId) {

            return;
        }

        setServiceId(id);

        setStylistId("");
        setStylists([]);

        setAvailability(null);
        setSelectedSlot(null);

        setLoadingStylists(Boolean(id));
        setLoadingSlots(false);

        setError("");
        setStylistError("");
        setSlotError("");
    }

    // Handle stylist selection

    function handleStylistChange(id: string) {

        if (id === stylistId) {

            return;
        }

        setStylistId(id);

        setAvailability(null);
        setSelectedSlot(null);

        setLoadingSlots(Boolean(id && date));

        setError("");
        setSlotError("");
    }

    // Handle date selection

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

    // Refresh availability manually

    function refreshAvailability() {

        setAvailability(null);
        setSelectedSlot(null);

        setLoadingSlots(true);

        setError("");
        setSlotError("");

        setRefreshKey(previous => previous + 1);
    }

    // Submit appointment

    async function handleSubmit(
        event: FormEvent<HTMLFormElement>
    ) {

        event.preventDefault();

        if (submitting || uncertainBooking) {

            return;
        }

        setError("");

        if (
            !serviceId ||
            !stylistId ||
            !selectedSlot ||
            !availability
        ) {

            setError(
                "Please select a service, stylist and time slot."
            );

            return;
        }

        if (!customer.name.trim()) {

            setError("Please enter your name.");

            return;
        }

        if (
            !/^[+]?[0-9]{10,15}$/.test(
                customer.phone.trim()
            )
        ) {

            setError(
                "Please enter a valid phone number."
            );

            return;
        }

        setSubmitting(true);

        try {

            const response =
                await createAppointment({

                    customerName:
                        customer.name.trim(),

                    customerPhone:
                        customer.phone.trim(),

                    customerEmail:
                        customer.email.trim()
                        || undefined,

                    serviceId,

                    stylistId,

                    startTime:
                        selectedSlot.startTime,

                    notes:
                        customer.notes.trim()
                        || undefined
                });

            setBooking(response);

            window.scrollTo({
                top: 0,
                behavior: "smooth"
            });

        } catch (error) {

            if (
                axios.isAxiosError<BookingConflictResponse>(
                    error
                ) &&
                error.response?.status === 409 &&
                error.response.data?.code ===
                    "SLOT_UNAVAILABLE"
            ) {

                const conflict =
                    error.response.data;

                setError(
                    "That slot is no longer available. " +
                    "Please select another available time."
                );

                setSelectedSlot(null);

                if (
                    Array.isArray(
                        conflict.availableSlots
                    )
                ) {

                    setAvailability(previous => {

                        if (!previous) {

                            return previous;
                        }

                        return {
                            ...previous,
                            slots: conflict.availableSlots,
                            message:
                                conflict.availableSlots.length
                                ? "Availability refreshed."
                                : "No available slots remaining."
                        };
                    });

                } else {

                    setAvailability(null);
                    setLoadingSlots(true);

                    setRefreshKey(
                        previous => previous + 1
                    );
                }

            } else if (
                axios.isAxiosError(error) &&
                (
                    !error.response ||
                    error.response.status >= 500
                )
            ) {

                setUncertainBooking(true);

                setError(
                    "We could not verify whether your booking " +
                    "was completed. Please contact the salon " +
                    "before attempting another booking."
                );

            } else {

                setError(
                    getErrorMessage(error)
                );
            }

        } finally {

            setSubmitting(false);
        }
    }

    // Reset booking form

    function startNewBooking() {

        setBooking(null);

        setServiceId("");
        setStylistId("");

        setStylists([]);

        setDate(getSalonDate());

        setAvailability(null);
        setSelectedSlot(null);

        setCustomer(initialCustomer);

        setError("");
        setStylistError("");
        setSlotError("");

        setLoadingStylists(false);
        setLoadingSlots(false);

        setUncertainBooking(false);
    }

    // Booking confirmation screen

    if (booking) {

        return (

            <main className="booking-page">

                <section className="booking-confirmation">

                    <CheckCircle2
                        size={64}
                        className="confirmation-icon"
                    />

                    <h1>Booking Confirmed!</h1>

                    <p>
                        Thank you, {booking.customerName}.
                        Your appointment has been booked.
                    </p>

                    <div className="booking-reference">

                        <span>Appointment reference</span>

                        <strong>
                            {booking.appointmentId}
                        </strong>

                    </div>

                    <div className="confirmation-details">

                        <div>
                            <span>Service</span>
                            <strong>
                                {booking.serviceName}
                            </strong>
                        </div>

                        <div>
                            <span>Stylist</span>
                            <strong>
                                {booking.stylistName}
                            </strong>
                        </div>

                        <div>
                            <span>Date</span>
                            <strong>
                                {formatAppointmentDate(
                                    booking.startTime
                                )}
                            </strong>
                        </div>

                        <div>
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

                        <div>
                            <span>Duration</span>
                            <strong>
                                {booking.durationMinutes}
                                {" minutes"}
                            </strong>
                        </div>

                        <div>
                            <span>Total price</span>
                            <strong>
                                {formatPrice(
                                    booking.price
                                )}
                            </strong>
                        </div>

                        <div>
                            <span>Status</span>
                            <strong className="confirmed-status">
                                {booking.status}
                            </strong>
                        </div>

                    </div>

                    <p className="booking-muted">
                        Save your appointment reference
                        for future booking management.
                    </p>

                    <button
                        className="booking-primary-button"
                        onClick={startNewBooking}
                    >
                        Book Another Appointment
                    </button>

                </section>

            </main>
        );
    }

    // Main booking form

    return (

        <main className="booking-page">

            <header className="booking-header">

                <Scissors size={36} />

                <h1>Book Your Appointment</h1>

                <p>
                    Choose your service, preferred stylist
                    and available appointment time.
                </p>

            </header>

            <form onSubmit={handleSubmit}>

                <fieldset
                    disabled={
                        submitting || uncertainBooking
                    }
                    className="booking-fieldset"
                >

                    <div className="booking-layout">

                        <div className="booking-main">

                            {/* Service selection */}

                            <section className="booking-card">

                                <h2>
                                    <Scissors size={20} />
                                    1. Select Service
                                </h2>

                                {loadingServices && (
                                    <p>Loading services...</p>
                                )}

                                {serviceError && (
                                    <div>
                                        <p className="booking-error">
                                            {serviceError}
                                        </p>

                                        <button
                                            type="button"
                                            className="booking-secondary-button"
                                            onClick={() => {
                                                setServiceError("");
                                                setLoadingServices(true);
                                                setServiceRefreshKey(
                                                    value => value + 1
                                                );
                                            }}
                                        >
                                            Retry
                                        </button>
                                    </div>
                                )}

                                {!loadingServices &&
                                    !serviceError &&
                                    services.length === 0 && (
                                        <p>
                                            No services available.
                                        </p>
                                    )}

                                <div className="service-options">

                                    {services.map(service => (

                                        <button
                                            key={service.id}
                                            type="button"
                                            aria-pressed={
                                                serviceId === service.id
                                            }
                                            className={
                                                "service-option " +
                                                (
                                                    serviceId === service.id
                                                    ? "selected"
                                                    : ""
                                                )
                                            }
                                            onClick={() =>
                                                handleServiceChange(
                                                    service.id
                                                )
                                            }
                                        >

                                            <div>

                                                <strong>
                                                    {service.name}
                                                </strong>

                                                <p>
                                                    {service.description}
                                                </p>

                                                <span>
                                                    <Clock size={14} />
                                                    {service.durationMinutes}
                                                    {" min"}
                                                </span>

                                            </div>

                                            <strong>
                                                {formatPrice(service.price)}
                                            </strong>

                                        </button>
                                    ))}

                                </div>

                            </section>

                            {/* Stylist selection */}

                            <section className="booking-card">

                                <h2>
                                    <UserRound size={20} />
                                    2. Select Stylist
                                </h2>

                                {!serviceId && (
                                    <p className="booking-muted">
                                        Select a service first.
                                    </p>
                                )}

                                {loadingStylists && (
                                    <p>Loading eligible stylists...</p>
                                )}

                                {stylistError && (
                                    <div>
                                        <p className="booking-error">
                                            {stylistError}
                                        </p>

                                        <button
                                            type="button"
                                            className="booking-secondary-button"
                                            onClick={() => {
                                                setStylistError("");
                                                setLoadingStylists(true);
                                                setStylistRefreshKey(
                                                    value => value + 1
                                                );
                                            }}
                                        >
                                            Retry
                                        </button>
                                    </div>
                                )}

                                {serviceId &&
                                    !loadingStylists &&
                                    !stylistError &&
                                    stylists.length === 0 && (

                                        <p>
                                            No eligible stylists available.
                                        </p>
                                    )}

                                <div className="stylist-options">

                                    {stylists.map(stylist => (

                                        <button
                                            key={stylist.id}
                                            type="button"
                                            aria-pressed={
                                                stylistId === stylist.id
                                            }
                                            className={
                                                "stylist-option " +
                                                (
                                                    stylistId === stylist.id
                                                    ? "selected"
                                                    : ""
                                                )
                                            }
                                            onClick={() =>
                                                handleStylistChange(
                                                    stylist.id
                                                )
                                            }
                                        >

                                            <div className="stylist-avatar">
                                                {stylist.name.charAt(0)}
                                            </div>

                                            <strong>
                                                {stylist.name}
                                            </strong>

                                        </button>
                                    ))}

                                </div>

                            </section>

                            {/* Date and time selection */}

                            <section className="booking-card">

                                <h2>
                                    <CalendarDays size={20} />
                                    3. Select Date and Time
                                </h2>

                                <div className="booking-form-group">

                                    <label htmlFor="booking-date">
                                        Appointment date
                                    </label>

                                    <input
                                        id="booking-date"
                                        type="date"
                                        value={date}
                                        min={getSalonDate()}
                                        max={getSalonDate(60)}
                                        required
                                        onChange={event =>
                                            handleDateChange(
                                                event.target.value
                                            )
                                        }
                                    />

                                </div>

                                <div className="slot-heading">

                                    <h3>Available slots (IST)</h3>

                                    {serviceId &&
                                        stylistId &&
                                        date && (

                                        <button
                                            type="button"
                                            className="booking-secondary-button"
                                            disabled={loadingSlots}
                                            onClick={refreshAvailability}
                                        >
                                            <RefreshCw size={15} />
                                            Refresh
                                        </button>
                                    )}

                                </div>

                                {!stylistId && (
                                    <p className="booking-muted">
                                        Select a stylist to view slots.
                                    </p>
                                )}

                                {loadingSlots && (
                                    <p>Checking availability...</p>
                                )}

                                {slotError && (
                                    <p className="booking-error">
                                        {slotError}
                                    </p>
                                )}

                                {availability &&
                                    availability.slots.length === 0 && (

                                    <div className="booking-notice">

                                        <AlertCircle size={20} />

                                        <p>
                                            {availability.message}
                                            {" "}
                                            Try another date or stylist.
                                        </p>

                                    </div>
                                )}

                                <div className="time-slots">

                                    {availability?.slots.map(slot => (

                                        <button
                                            key={slot.startTime}
                                            type="button"
                                            aria-pressed={
                                                selectedSlot?.startTime
                                                === slot.startTime
                                            }
                                            className={
                                                "time-slot " +
                                                (
                                                    selectedSlot?.startTime
                                                    === slot.startTime
                                                    ? "selected"
                                                    : ""
                                                )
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

                                {selectedSlot && (

                                    <p className="selected-time">

                                        Selected:
                                        {" "}
                                        {selectedSlot.localStartTime}
                                        {" - "}
                                        {selectedSlot.localEndTime}
                                        {" IST"}

                                    </p>
                                )}

                            </section>

                            {/* Customer information */}

                            <section className="booking-card">

                                <h2>
                                    <UserRound size={20} />
                                    4. Your Details
                                </h2>

                                <div className="booking-form-group">

                                    <label htmlFor="customer-name">
                                        Full name *
                                    </label>

                                    <input
                                        id="customer-name"
                                        type="text"
                                        autoComplete="name"
                                        required
                                        maxLength={100}
                                        value={customer.name}
                                        onChange={event =>
                                            setCustomer(previous => ({
                                                ...previous,
                                                name: event.target.value
                                            }))
                                        }
                                    />

                                </div>

                                <div className="booking-form-group">

                                    <label htmlFor="customer-phone">
                                        Phone number *
                                    </label>

                                    <input
                                        id="customer-phone"
                                        type="tel"
                                        autoComplete="tel"
                                        required
                                        maxLength={16}
                                        value={customer.phone}
                                        onChange={event =>
                                            setCustomer(previous => ({
                                                ...previous,
                                                phone: event.target.value
                                            }))
                                        }
                                    />

                                </div>

                                <div className="booking-form-group">

                                    <label htmlFor="customer-email">
                                        Email (optional)
                                    </label>

                                    <input
                                        id="customer-email"
                                        type="email"
                                        autoComplete="email"
                                        maxLength={150}
                                        value={customer.email}
                                        onChange={event =>
                                            setCustomer(previous => ({
                                                ...previous,
                                                email: event.target.value
                                            }))
                                        }
                                    />

                                </div>

                                <div className="booking-form-group">

                                    <label htmlFor="customer-notes">
                                        Additional notes (optional)
                                    </label>

                                    <textarea
                                        id="customer-notes"
                                        rows={3}
                                        maxLength={500}
                                        placeholder="Any styling preferences?"
                                        value={customer.notes}
                                        onChange={event =>
                                            setCustomer(previous => ({
                                                ...previous,
                                                notes: event.target.value
                                            }))
                                        }
                                    />

                                </div>

                            </section>

                        </div>

                        {/* Booking summary */}

                        <aside className="booking-summary">

                            <section className="booking-card">

                                <h2>Booking Summary</h2>

                                <div className="summary-row">

                                    <span>Service</span>

                                    <strong>
                                        {selectedService?.name
                                            || "Not selected"}
                                    </strong>

                                </div>

                                <div className="summary-row">

                                    <span>Stylist</span>

                                    <strong>
                                        {selectedStylist?.name
                                            || "Not selected"}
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
                                        {selectedSlot?.localStartTime
                                            || "Not selected"}
                                    </strong>

                                </div>

                                <div className="summary-row">

                                    <span>Duration</span>

                                    <strong>
                                        {
                                            availability?.durationMinutes
                                            ?? selectedService?.durationMinutes
                                            ?? 0
                                        }
                                        {" min"}
                                    </strong>

                                </div>

                                <div className="summary-total">

                                    <span>Total price</span>

                                    <strong>
                                        {formatPrice(
                                            availability?.price
                                            ?? selectedService?.price
                                            ?? 0
                                        )}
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

                                <button
                                    type="submit"
                                    className="booking-primary-button"
                                    disabled={
                                        submitting ||
                                        uncertainBooking ||
                                        !selectedSlot ||
                                        !customer.name.trim() ||
                                        !customer.phone.trim()
                                    }
                                >

                                    {submitting
                                        ? "Confirming..."
                                        : "Confirm Appointment"}

                                </button>

                                <p className="booking-muted">

                                    Your appointment is confirmed
                                    only after successful booking.

                                </p>

                            </section>

                        </aside>

                    </div>

                </fieldset>

            </form>

        </main>
    );
}