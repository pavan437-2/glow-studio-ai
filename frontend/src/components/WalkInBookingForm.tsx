import {
    useEffect,
    useRef,
    useState,
} from "react";

import type { SubmitEvent } from "react";

import axios from "axios";

import {
    UserPlus,
    X,
    RefreshCw,
    CheckCircle2,
    AlertCircle,
    Copy,
    KeyRound,
    CalendarDays,
    Clock,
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
} from "../types/appointment";

import {
    getActiveServices,
} from "../services/salonService";

import {
    getEligibleStylists,
} from "../services/stylistService";

import {
    getAvailability,
} from "../services/availabilityService";

import {
    createWalkInAppointment,
} from "../services/dayViewService";

import {
    getSalonDate,
    formatAppointmentDate,
    formatAppointmentTime,
    formatPrice,
} from "../utils/dateTime";

import "./WalkInBookingForm.css";

interface WalkInBookingFormProps {

    initialDate: string;

    onClose: () => void;

    onSuccess: (booking: BookingResponse) => void;
}

const initialCustomer = {

    name: "",

    phone: "",

    email: "",

    notes: "",
};

function getErrorMessage(
    error: unknown,
    fallback: string
): string {

    if (axios.isAxiosError(error)) {

        const data = error.response?.data;

        if (typeof data?.message === "string") {

            return data.message;
        }

        if (typeof data?.detail === "string") {

            return data.detail;
        }
    }

    return fallback;
}

function WalkInBookingForm({

    initialDate,

    onClose,

    onSuccess,

}: WalkInBookingFormProps) {

    // Service and stylist data.

    const [services, setServices] =
        useState<SalonService[]>([]);

    const [stylists, setStylists] =
        useState<Stylist[]>([]);

    // Appointment selections.

    const [serviceId, setServiceId] =
        useState("");

    const [stylistId, setStylistId] =
        useState("");

    const [date, setDate] = useState(() => {

        const today = getSalonDate();

        const maxDate = getSalonDate(60);

        return initialDate >= today
            && initialDate <= maxDate

            ? initialDate

            : today;
    });

    // Availability.

    const [availability, setAvailability] =
        useState<AvailabilityResponse | null>(null);

    const [selectedSlot, setSelectedSlot] =
        useState<AvailableSlot | null>(null);

    // Customer information.

    const [customer, setCustomer] =
        useState(initialCustomer);

    // Loading states.

    const [loadingServices, setLoadingServices] =
        useState(true);

    const [loadingStylists, setLoadingStylists] =
        useState(false);

    const [loadingSlots, setLoadingSlots] =
        useState(false);

    const [submitting, setSubmitting] =
        useState(false);

    // Errors.

    const [serviceError, setServiceError] =
        useState("");

    const [stylistError, setStylistError] =
        useState("");

    const [slotError, setSlotError] =
        useState("");

    const [error, setError] =
        useState("");

    // Refresh controls.

    const [serviceRefreshKey, setServiceRefreshKey] =
        useState(0);

    const [stylistRefreshKey, setStylistRefreshKey] =
        useState(0);

    const [slotRefreshKey, setSlotRefreshKey] =
        useState(0);

    // Booking result.

    const [booking, setBooking] =
        useState<BookingResponse | null>(null);

    const [uncertainBooking, setUncertainBooking] =
        useState(false);

    const [credentialsCopied, setCredentialsCopied] =
        useState(false);

    const [copyError, setCopyError] =
        useState("");

    const submissionLock = useRef(false);

    // Selected service and stylist.

    const selectedService = services.find(

        service => service.id === serviceId
    );

    const selectedStylist = stylists.find(

        stylist => stylist.id === stylistId
    );

    // 1. Retrieve active services.

    useEffect(() => {

        let cancelled = false;

        async function loadServices() {

            setLoadingServices(true);

            setServiceError("");

            try {

                const response =
                    await getActiveServices();

                if (!cancelled) {

                    setServices(response);
                }

            } catch (error) {

                if (!cancelled) {

                    setServiceError(

                        getErrorMessage(
                            error,
                            "Unable to load salon services."
                        )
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

    // 2. Retrieve eligible stylists.

    useEffect(() => {

        if (!serviceId) {

            return;
        }

        const controller =
            new AbortController();

        async function loadStylists() {

            setLoadingStylists(true);

            setStylistError("");

            try {

                const response =
                    await getEligibleStylists(

                        serviceId,

                        controller.signal
                    );

                if (!controller.signal.aborted) {

                    setStylists(response);
                }

            } catch (error) {

                if (

                    axios.isCancel(error)

                    || controller.signal.aborted

                ) {

                    return;
                }

                setStylistError(

                    getErrorMessage(
                        error,
                        "Unable to load eligible stylists."
                    )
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

    // 3. Retrieve service-specific availability.

    useEffect(() => {

        if (!serviceId || !stylistId || !date) {

            return;
        }

        const controller =
            new AbortController();

        async function loadSlots() {

            setLoadingSlots(true);

            setSlotError("");

            setAvailability(null);

            setSelectedSlot(null);

            try {

                const response =
                    await getAvailability(

                        serviceId,

                        stylistId,

                        date,

                        controller.signal
                    );

                if (!controller.signal.aborted) {

                    setAvailability(response);
                }

            } catch (error) {

                if (

                    axios.isCancel(error)

                    || controller.signal.aborted

                ) {

                    return;
                }

                setSlotError(

                    getErrorMessage(
                        error,
                        "Unable to retrieve available times."
                    )
                );

            } finally {

                if (!controller.signal.aborted) {

                    setLoadingSlots(false);
                }
            }
        }

        void loadSlots();

        return () => {

            controller.abort();
        };

    }, [
        serviceId,
        stylistId,
        date,
        slotRefreshKey,
    ]);

    // 4. Handle service changes.

    function handleServiceChange(id: string) {

        setServiceId(id);

        setStylistId("");

        setStylists([]);

        setAvailability(null);

        setSelectedSlot(null);

        setLoadingStylists(Boolean(id));

        setLoadingSlots(false);

        setStylistError("");

        setSlotError("");

        setError("");
    }

    // 5. Handle stylist changes.

    function handleStylistChange(id: string) {

        setStylistId(id);

        setAvailability(null);

        setSelectedSlot(null);

        setLoadingSlots(Boolean(id && date));

        setSlotError("");

        setError("");
    }

    // 6. Handle date changes.

    function handleDateChange(value: string) {

        setDate(value);

        setAvailability(null);

        setSelectedSlot(null);

        setLoadingSlots(
            Boolean(serviceId && stylistId && value)
        );

        setSlotError("");

        setError("");
    }

    // 7. Refresh availability.

    function refreshAvailability() {

        setAvailability(null);

        setSelectedSlot(null);

        setLoadingSlots(
            Boolean(serviceId && stylistId && date)
        );

        setSlotError("");

        setSlotRefreshKey(previous => previous + 1);
    }

    // 8. Create walk-in appointment.

    async function handleSubmit(

        event: SubmitEvent<HTMLFormElement>

    ) {

        event.preventDefault();

        if (

            submissionLock.current

            || submitting

            || uncertainBooking

            || booking

        ) {

            return;
        }

        setError("");

        if (

            loadingServices

            || loadingStylists

            || loadingSlots

            || serviceError

            || stylistError

            || slotError

        ) {

            setError(
                "Please wait until appointment information is loaded."
            );

            return;
        }

        if (!selectedService) {

            setError("Please select a service.");

            return;
        }

        if (!selectedStylist) {

            setError("Please select a stylist.");

            return;
        }

        if (

            !date

            || date < getSalonDate()

            || date > getSalonDate(60)

        ) {

            setError("Please select a valid appointment date.");

            return;
        }

        if (

            !selectedSlot

            || !availability?.slots.some(

                slot =>
                    slot.startTime === selectedSlot.startTime

            )

        ) {

            setError(
                "Please select an available appointment time."
            );

            return;
        }

        const name = customer.name.trim();

        const phone = customer.phone.trim();

        if (!name) {

            setError("Please enter the customer's name.");

            return;
        }

        if (!/^\+?[0-9]{10,15}$/.test(phone)) {

            setError("Please enter a valid phone number.");

            return;
        }

        if (

            new Date(selectedSlot.startTime).getTime()

            <= Date.now()

        ) {

            refreshAvailability();

            setError(

                "The selected time has passed. "
                + "Please choose another slot."
            );

            return;
        }

        const confirmed = window.confirm(

            `Confirm ${selectedService.name} for ${name} `
            + `with ${selectedStylist.name} at `
            + `${selectedSlot.localStartTime} IST on ${date}?`
        );

        if (!confirmed) {

            return;
        }

        const request: BookingRequest = {

            customerName: name,

            customerPhone: phone,

            customerEmail:
                customer.email.trim() || undefined,

            serviceId,

            stylistId,

            startTime: selectedSlot.startTime,

            notes:
                customer.notes.trim() || undefined,
        };

        submissionLock.current = true;

        setSubmitting(true);

        let result: BookingResponse | null = null;

        try {

            result =
                await createWalkInAppointment(request);

            setBooking(result);

            setCredentialsCopied(false);

            setUncertainBooking(false);

        } catch (error) {

            if (

                axios.isAxiosError(error)

                && error.response?.status === 409

            ) {

                refreshAvailability();

                setError(

                    "This slot is no longer available. "
                    + "Please select another time."
                );

            } else if (

                !axios.isAxiosError(error)

                || !error.response

                || error.response.status >= 500

            ) {

                // The booking may have succeeded even
                // if the response was not received.

                setUncertainBooking(true);

                setError(

                    "The booking result could not be verified. "
                    + "Check the daily appointment dashboard "
                    + "before attempting another booking."
                );

            } else {

                setError(

                    getErrorMessage(
                        error,
                        "Unable to create walk-in appointment."
                    )
                );
            }

        } finally {

            submissionLock.current = false;

            setSubmitting(false);
        }

        // Refresh parent dashboard only after
        // receiving a successful booking response.

        if (result) {

            onSuccess(result);
        }
    }

    // 9. Copy management credentials.

    async function copyCredentials() {

        if (!booking?.managementToken) {

            return;
        }

        setCopyError("");

        try {

            await navigator.clipboard.writeText(

                `Appointment ID: ${booking.appointmentId}\n`

                + `Management Token: ${booking.managementToken}`
            );

            setCredentialsCopied(true);

        } catch {

            setCopyError(

                "Unable to copy credentials. "
                + "Please copy them manually."
            );
        }
    }

    // 10. Close the form safely.

    function handleClose() {

        if (submissionLock.current || submitting) {

            return;
        }

        if (uncertainBooking) {

            const confirmed = window.confirm(

                "The booking result is uncertain. "
                + "Close this form and check the dashboard "
                + "before creating another booking?"
            );

            if (!confirmed) {

                return;
            }
        }

        if (booking?.managementToken) {

            const confirmed = window.confirm(

                "Have you securely provided the appointment ID "
                + "and management token to the customer? "
                + "The token will not be displayed again here."
            );

            if (!confirmed) {

                return;
            }
        }

        onClose();
    }

    const formDisabled =

        submitting || uncertainBooking;

    const canSubmit =

        !formDisabled

        && !loadingServices

        && !loadingStylists

        && !loadingSlots

        && !serviceError

        && !stylistError

        && !slotError

        && Boolean(

            selectedService

            && selectedStylist

            && selectedSlot

            && date
        );

    // 11. Booking confirmation screen.

    if (booking) {

        return (

            <section className="wib-panel">

                <div className="wib-header">

                    <div className="wib-heading">

                        <CheckCircle2 size={30} />

                        <h2>
                            Walk-In Booking Confirmed
                        </h2>

                    </div>

                    <button
                        type="button"
                        className="wib-close"
                        aria-label="Close confirmation"
                        onClick={handleClose}
                    >

                        <X size={22} />

                    </button>

                </div>

                <div className="wib-success">

                    <CheckCircle2 size={22} />

                    Appointment successfully created.

                </div>

                <div className="wib-confirmation-grid">

                    <div>

                        <span>Customer</span>

                        <strong>
                            {booking.customerName}
                        </strong>

                    </div>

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

                            {" – "}

                            {formatAppointmentTime(
                                booking.endTime
                            )}

                        </strong>

                    </div>

                    <div>

                        <span>Duration</span>

                        <strong>

                            {booking.durationMinutes} minutes

                        </strong>

                    </div>

                    <div>

                        <span>Price</span>

                        <strong>

                            {formatPrice(booking.price)}

                        </strong>

                    </div>

                    <div>

                        <span>Booking Source</span>

                        <strong>
                            {booking.source}
                        </strong>

                    </div>

                    <div>

                        <span>Status</span>

                        <strong>
                            {booking.status}
                        </strong>

                    </div>

                </div>

                <div className="wib-credentials">

                    <h3>

                        <KeyRound size={20} />

                        Customer Booking Credentials

                    </h3>

                    <p>

                        Provide these credentials privately
                        to the customer so they can cancel
                        or reschedule their appointment.

                    </p>

                    <label>Appointment ID</label>

                    <code>
                        {booking.appointmentId}
                    </code>

                    <label>Private Management Token</label>

                    <code>

                        {booking.managementToken

                            || "Management token unavailable"}

                    </code>

                    <button
                        type="button"
                        className="wib-button wib-secondary"
                        onClick={() => void copyCredentials()}
                        disabled={!booking.managementToken}
                    >

                        {credentialsCopied

                            ? <CheckCircle2 size={17} />

                            : <Copy size={17} />}

                        {credentialsCopied

                            ? "Credentials Copied"

                            : "Copy Booking Credentials"}

                    </button>

                    {copyError && (

                        <p
                            className="wib-error"
                            role="alert"
                        >

                            {copyError}

                        </p>

                    )}

                    {!booking.managementToken && (

                        <p className="wib-error">

                            Booking confirmed, but the
                            management token was not returned.
                            Do not create a duplicate booking.

                        </p>

                    )}

                </div>

                <div className="wib-actions">

                    <button
                        type="button"
                        className="wib-button wib-primary"
                        onClick={handleClose}
                    >

                        Done

                    </button>

                </div>

            </section>
        );
    }

    // 12. Main walk-in booking form.

    return (

        <section className="wib-panel">

            <div className="wib-header">

                <div>

                    <div className="wib-heading">

                        <UserPlus size={28} />

                        <h2>New Walk-In Booking</h2>

                    </div>

                    <p>

                        Create an appointment for a
                        customer visiting the salon.

                    </p>

                </div>

                <button
                    type="button"
                    className="wib-close"
                    aria-label="Close walk-in form"
                    disabled={submitting}
                    onClick={handleClose}
                >

                    <X size={22} />

                </button>

            </div>

            <form onSubmit={handleSubmit}>

                <fieldset
                    className="wib-fieldset"
                    disabled={formDisabled}
                >

                    <h3>Appointment Information</h3>

                    {/* Service selection */}

                    <div className="wib-field">

                        <label htmlFor="wib-service">

                            Select Service *

                        </label>

                        <select
                            id="wib-service"
                            value={serviceId}
                            disabled={loadingServices}
                            onChange={event =>
                                handleServiceChange(
                                    event.target.value
                                )
                            }
                            required
                        >

                            <option value="">

                                {loadingServices

                                    ? "Loading services..."

                                    : "Select a service"}

                            </option>

                            {services.map(service => (

                                <option
                                    key={service.id}
                                    value={service.id}
                                >

                                    {service.name}

                                    {" — "}

                                    {formatPrice(service.price)}

                                    {" ("}

                                    {service.durationMinutes}

                                    {" min)"}

                                </option>

                            ))}

                        </select>

                        {serviceError && (

                            <div className="wib-error">

                                <p>{serviceError}</p>

                                <button
                                    type="button"
                                    className="wib-button wib-secondary"
                                    onClick={() => {

                                        handleServiceChange("");

                                        setServices([]);

                                        setServiceRefreshKey(
                                            previous => previous + 1
                                        );
                                    }}
                                >

                                    Retry

                                </button>

                            </div>

                        )}

                        {!loadingServices
                            && !serviceError
                            && services.length === 0 && (

                            <p className="wib-muted">

                                No active services available.

                            </p>

                        )}

                    </div>

                    {/* Stylist selection */}

                    <div className="wib-field">

                        <label htmlFor="wib-stylist">

                            Select Stylist *

                        </label>

                        <select
                            id="wib-stylist"
                            value={stylistId}
                            disabled={
                                !serviceId || loadingStylists
                            }
                            onChange={event =>
                                handleStylistChange(
                                    event.target.value
                                )
                            }
                            required
                        >

                            <option value="">

                                {!serviceId

                                    ? "Select a service first"

                                    : loadingStylists

                                        ? "Loading stylists..."

                                        : "Select a stylist"}

                            </option>

                            {stylists.map(stylist => (

                                <option
                                    key={stylist.id}
                                    value={stylist.id}
                                >

                                    {stylist.name}

                                </option>

                            ))}

                        </select>

                        {stylistError && (

                            <div className="wib-error">

                                <p>{stylistError}</p>

                                <button
                                    type="button"
                                    className="wib-button wib-secondary"
                                    onClick={() => {

                                        handleStylistChange("");

                                        setStylists([]);

                                        setLoadingStylists(true);

                                        setStylistRefreshKey(
                                            previous => previous + 1
                                        );
                                    }}
                                >

                                    Retry

                                </button>

                            </div>

                        )}

                        {serviceId
                            && !loadingStylists
                            && !stylistError
                            && stylists.length === 0 && (

                            <p className="wib-muted">

                                No eligible stylists found
                                for this service.

                            </p>

                        )}

                    </div>

                    {/* Date selection */}

                    <div className="wib-field">

                        <label htmlFor="wib-date">

                            <CalendarDays size={17} />

                            Appointment Date *

                        </label>

                        <input
                            id="wib-date"
                            type="date"
                            value={date}
                            min={getSalonDate()}
                            max={getSalonDate(60)}
                            disabled={!stylistId}
                            onChange={event =>
                                handleDateChange(
                                    event.target.value
                                )
                            }
                            required
                        />

                    </div>

                    {/* Available appointment times */}

                    <div className="wib-field">

                        <div className="wib-slot-header">

                            <label>

                                <Clock size={17} />

                                Available Times (IST)

                            </label>

                            <button
                                type="button"
                                className="wib-button wib-secondary"
                                disabled={
                                    !serviceId
                                    || !stylistId
                                    || !date
                                    || loadingSlots
                                }
                                onClick={refreshAvailability}
                            >

                                <RefreshCw size={15} />

                                Refresh

                            </button>

                        </div>

                        {!stylistId && (

                            <p className="wib-muted">

                                Select a service and stylist
                                to retrieve available times.

                            </p>

                        )}

                        {loadingSlots && (

                            <p className="wib-muted">

                                Checking available appointments...

                            </p>

                        )}

                        {slotError && (

                            <div className="wib-error">

                                {slotError}

                            </div>

                        )}

                        {availability && !loadingSlots && (

                            <>

                                {availability.slots.length === 0 ? (

                                    <div className="wib-notice">

                                        {availability.message

                                            || "No available times found."}

                                    </div>

                                ) : (

                                    <div className="wib-slots">

                                        {availability.slots.map(slot => (

                                            <button
                                                type="button"
                                                key={slot.startTime}
                                                className={

                                                    `wib-slot ${

                                                        selectedSlot?.startTime
                                                            === slot.startTime

                                                            ? "selected"

                                                            : ""
                                                    }`
                                                }
                                                aria-pressed={
                                                    selectedSlot?.startTime
                                                        === slot.startTime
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

                            </>

                        )}

                        {selectedSlot && (

                            <p className="wib-selected-time">

                                Selected time:

                                {" "}

                                {selectedSlot.localStartTime}

                                {" – "}

                                {selectedSlot.localEndTime}

                                {" IST"}

                            </p>

                        )}

                    </div>

                    {/* Customer information */}

                    <h3 className="wib-section-title">

                        Customer Information

                    </h3>

                    <div className="wib-field">

                        <label htmlFor="wib-name">

                            Customer Name *

                        </label>

                        <input
                            id="wib-name"
                            type="text"
                            placeholder="Enter customer name"
                            value={customer.name}
                            maxLength={100}
                            onChange={event =>
                                setCustomer(previous => ({
                                    ...previous,
                                    name: event.target.value,
                                }))
                            }
                            required
                        />

                    </div>

                    <div className="wib-field">

                        <label htmlFor="wib-phone">

                            Phone Number *

                        </label>

                        <input
                            id="wib-phone"
                            type="tel"
                            placeholder="Enter customer phone number"
                            value={customer.phone}
                            maxLength={16}
                            onChange={event =>
                                setCustomer(previous => ({
                                    ...previous,
                                    phone: event.target.value,
                                }))
                            }
                            required
                        />

                    </div>

                    <div className="wib-field">

                        <label htmlFor="wib-email">

                            Email Address (Optional)

                        </label>

                        <input
                            id="wib-email"
                            type="email"
                            placeholder="Enter customer email"
                            value={customer.email}
                            maxLength={150}
                            onChange={event =>
                                setCustomer(previous => ({
                                    ...previous,
                                    email: event.target.value,
                                }))
                            }
                        />

                    </div>

                    <div className="wib-field">

                        <label htmlFor="wib-notes">

                            Notes (Optional)

                        </label>

                        <textarea
                            id="wib-notes"
                            rows={3}
                            maxLength={500}
                            placeholder="Any special requests?"
                            value={customer.notes}
                            onChange={event =>
                                setCustomer(previous => ({
                                    ...previous,
                                    notes: event.target.value,
                                }))
                            }
                        />

                    </div>

                    {/* Booking summary */}

                    <div className="wib-summary">

                        <h3>Booking Summary</h3>

                        <div>

                            <span>Service</span>

                            <strong>

                                {selectedService?.name
                                    || "Not selected"}

                            </strong>

                        </div>

                        <div>

                            <span>Stylist</span>

                            <strong>

                                {selectedStylist?.name
                                    || "Not selected"}

                            </strong>

                        </div>

                        <div>

                            <span>Date</span>

                            <strong>
                                {date || "Not selected"}
                            </strong>

                        </div>

                        <div>

                            <span>Time</span>

                            <strong>

                                {selectedSlot

                                    ? `${selectedSlot.localStartTime} – ${selectedSlot.localEndTime}`

                                    : "Not selected"}

                            </strong>

                        </div>

                        <div>

                            <span>Duration</span>

                            <strong>

                                {availability?.durationMinutes

                                    ?? selectedService?.durationMinutes

                                    ?? 0}

                                {" minutes"}

                            </strong>

                        </div>

                        <div>

                            <span>Booking Source</span>

                            <strong>WALK_IN</strong>

                        </div>

                        <div className="wib-total">

                            <span>Total Price</span>

                            <strong>

                                {formatPrice(

                                    availability?.price

                                    ?? selectedService?.price

                                    ?? 0
                                )}

                            </strong>

                        </div>

                    </div>

                </fieldset>

                {error && (

                    <div
                        className="wib-error wib-message"
                        role="alert"
                    >

                        <AlertCircle size={20} />

                        {error}

                    </div>

                )}

                {uncertainBooking && (

                    <div className="wib-notice">

                        Do not submit another booking until
                        you verify whether this appointment
                        was already created.

                    </div>

                )}

                <div className="wib-actions">

                    <button
                        type="button"
                        className="wib-button wib-secondary"
                        disabled={submitting}
                        onClick={handleClose}
                    >

                        {uncertainBooking

                            ? "Close and Verify Booking"

                            : "Cancel"}

                    </button>

                    <button
                        type="submit"
                        className="wib-button wib-primary"
                        disabled={!canSubmit}
                    >

                        <CheckCircle2 size={18} />

                        {submitting

                            ? "Creating Appointment..."

                            : "Confirm Walk-In Booking"}

                    </button>

                </div>

            </form>

        </section>
    );
}

export default WalkInBookingForm;