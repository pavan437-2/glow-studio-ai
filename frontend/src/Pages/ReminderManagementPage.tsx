import {

    useCallback,

    useEffect,

    useRef,

    useState

} from "react";

import axios from "axios";

import { Link } from "react-router-dom";

import {

    ArrowLeft,

    BellRing,

    CalendarDays,

    FileText,

    Send,

    Archive,

    RefreshCw,

    Sparkles,

    LoaderCircle,

    AlertCircle,

    CheckCircle2,

    Clock,

    UserRound,

    Scissors,

    Copy,

    MessageCircle,

    Save,

    Trash2,

    History,

    Info

} from "lucide-react";

import {

    getUpcomingReminderAppointments,

    getReminderStats,

    getReminders,

    generateReminder,

    updateReminderMessage,

    markReminderSent,

    discardReminder

} from "../services/reminderService";

import type {

    ReminderAppointmentResponse,

    ReminderStatsResponse,

    ReminderLogResponse,

    ReminderLanguage,

    ReminderChannel,

    ReminderStatus

} from "../types/reminder";

import "./ReminderManagementPage.css";


// Format appointment date and time in IST.

function formatDateTime(value: string): string {

    return new Intl.DateTimeFormat("en-IN", {

        day: "numeric",

        month: "short",

        year: "numeric",

        hour: "numeric",

        minute: "2-digit",

        timeZone: "Asia/Kolkata"

    }).format(new Date(value));
}


// Convert phone number into WhatsApp format.

function normalizePhone(
    phone: string | null
): string | null {

    if (!phone) {

        return null;
    }

    const trimmed = phone.trim();

    if (!/^[+\d\s()-]+$/.test(trimmed)) {

        return null;
    }

    const digits = trimmed.replace(/\D/g, "");

    // Indian domestic mobile number.

    if (/^[6-9]\d{9}$/.test(digits)) {

        return `91${digits}`;
    }

    // Explicit international number.

    if (

        trimmed.startsWith("+") &&

        /^[1-9]\d{7,14}$/.test(digits)

    ) {

        return digits;
    }

    // Indian number with country code.

    if (/^91[6-9]\d{9}$/.test(digits)) {

        return digits;
    }

    return null;
}


// Convert API errors into readable messages.

function getErrorMessage(

    error: unknown,

    fallback: string

): string {

    if (axios.isAxiosError(error)) {

        const status = error.response?.status;

        if (status === 401) {

            return "Your session has expired. Please log in again.";
        }

        if (status === 403) {

            return "Access denied or security token expired. Please refresh.";
        }

        if (status === 404) {

            return "The selected appointment or reminder no longer exists.";
        }

        if (status === 409) {

            return "The appointment or reminder has changed. Refresh the page and review its current details.";
        }

        if (status === 429) {

            return "The AI assistant is busy. Please try again later.";
        }

        if (error.code === "ECONNABORTED") {

            return "The request timed out. Refresh reminder history before trying again.";
        }

        if (!error.response) {

            return "Unable to connect to the backend. Refresh to check whether your last action was saved.";
        }
    }

    return fallback;
}


export default function ReminderManagementPage() {

    const [appointments, setAppointments] =
        useState<ReminderAppointmentResponse[]>([]);

    const [stats, setStats] =
        useState<ReminderStatsResponse | null>(null);

    const [logs, setLogs] =
        useState<ReminderLogResponse[]>([]);

    const [days, setDays] =
        useState(2);

    const [activeTab, setActiveTab] =
        useState<"upcoming" | "history">("upcoming");

    const [statusFilter, setStatusFilter] =
        useState<"ALL" | ReminderStatus>("ALL");

    const [selectedAppointmentId, setSelectedAppointmentId] =
        useState("");

    const [language, setLanguage] =
        useState<ReminderLanguage>("ENGLISH");

    const [channel, setChannel] =
        useState<ReminderChannel>("WHATSAPP");

    const [activeReminder, setActiveReminder] =
        useState<ReminderLogResponse | null>(null);

    const [message, setMessage] =
        useState("");

    const [sentConfirmed, setSentConfirmed] =
        useState(false);

    const [loading, setLoading] =
        useState(true);

    const [busy, setBusy] =
        useState(false);

    const [error, setError] =
        useState("");

    const [success, setSuccess] =
        useState("");

    const requestLock =
        useRef(false);

    const loadController =
        useRef<AbortController | null>(null);


    // Selected appointment from actual database data.

    const selectedAppointment =
        appointments.find(

            appointment =>

                appointment.appointmentId
                    === selectedAppointmentId

        ) ?? null;


    const hasUnsavedChanges =

        activeReminder?.status === "DRAFT" &&

        message.trim() !== activeReminder.message;


    // Check whether the reminder still matches
    // the currently loaded appointment information.

    const reminderAppointment =
        appointments.find(

            appointment =>

                appointment.appointmentId
                    === activeReminder?.appointmentId

        ) ?? null;


    const reminderMatchesAppointment =

        activeReminder !== null &&

        reminderAppointment !== null &&

        activeReminder.appointmentStartTime
            === reminderAppointment.startTime &&

        activeReminder.customerName
            === reminderAppointment.customerName &&

        activeReminder.serviceName
            === reminderAppointment.serviceName &&

        activeReminder.stylistName
            === reminderAppointment.stylistName;


    const canUseDraft =

        activeReminder?.status === "DRAFT" &&

        reminderMatchesAppointment &&

        !loading &&

        !error;


    // Load appointments, statistics and history.

    const loadData = useCallback(async () => {

        loadController.current?.abort();

        const controller =
            new AbortController();

        loadController.current = controller;

        setLoading(true);

        setError("");

        try {

            const [

                appointmentData,

                statsData,

                reminderData

            ] = await Promise.all([

                getUpcomingReminderAppointments(

                    days,

                    controller.signal
                ),

                getReminderStats(

                    days,

                    controller.signal
                ),

                getReminders(

                    undefined,

                    undefined,

                    controller.signal
                )
            ]);

            if (controller.signal.aborted) {

                return;
            }

            setAppointments(appointmentData);

            setStats(statsData);

            setLogs(reminderData);

            setSelectedAppointmentId(previous => {

                const exists = appointmentData.some(

                    appointment =>

                        appointment.appointmentId
                            === previous
                );

                return exists ? previous : "";
            });

        } catch (requestError) {

            if (!controller.signal.aborted) {

                setError(

                    getErrorMessage(

                        requestError,

                        "Unable to load reminder information."
                    )
                );
            }

        } finally {

            if (!controller.signal.aborted) {

                setLoading(false);
            }
        }

    }, [days]);


    useEffect(() => {

    const controllerRef = loadController;

    const timer = window.setTimeout(() => {

        void loadData();

    }, 0);

    return () => {

        window.clearTimeout(timer);

        controllerRef.current?.abort();
    };

}, [loadData]);


    // Prevent duplicate mutation requests.

    function beginAction(): boolean {

        if (requestLock.current || loading) {

            return false;
        }

        requestLock.current = true;

        setBusy(true);

        setError("");

        setSuccess("");

        return true;
    }


    function endAction() {

        requestLock.current = false;

        setBusy(false);
    }


    // Confirm before abandoning unsaved changes.

    function confirmLeaveDraft(): boolean {

        if (!hasUnsavedChanges) {

            return true;
        }

        return window.confirm(

            "You have unsaved message changes. Discard these changes?"
        );
    }


    // Select an upcoming appointment.

    function handleSelectAppointment(

        appointment: ReminderAppointmentResponse

    ) {

        if (busy || !confirmLeaveDraft()) {

            return;
        }

        setSelectedAppointmentId(
            appointment.appointmentId
        );

        setActiveReminder(null);

        setMessage("");

        setSentConfirmed(false);

        setError("");

        setSuccess("");
    }


    // Generate reminder using backend Gemini API.

    async function handleGenerate() {

        if (!selectedAppointment) {

            setError("Please select an appointment.");

            return;
        }

        if (!confirmLeaveDraft()) {

            return;
        }

        if (!beginAction()) {

            return;
        }

        try {

            const response = await generateReminder({

                appointmentId:
                    selectedAppointment.appointmentId,

                language,

                channel
            });

            setActiveReminder(response);

            setMessage(response.message);

            setSentConfirmed(false);

            await loadData();

            setSuccess(

                response.aiGenerated

                    ? "AI reminder draft is ready."

                    : "Template-based reminder draft is ready."
            );

        } catch (requestError) {

            setError(

                getErrorMessage(

                    requestError,

                    "Unable to generate reminder."
                )
            );

        } finally {

            endAction();
        }
    }


    // Open an existing reminder from history.

    function handleOpenReminder(
        reminder: ReminderLogResponse
    ) {

        if (busy || !confirmLeaveDraft()) {

            return;
        }

        setActiveReminder(reminder);

        setSelectedAppointmentId(
            reminder.appointmentId
        );

        setMessage(reminder.message);

        setLanguage(reminder.language);

        setChannel(reminder.channel);

        setSentConfirmed(false);

        setError("");

        setSuccess("");
    }


    // Save edited message.

    async function handleSaveMessage() {

        if (!activeReminder || !canUseDraft) {

            return;
        }

        if (!message.trim()) {

            setError("Reminder message cannot be empty.");

            return;
        }

        if (!beginAction()) {

            return;
        }

        try {

            const response =
                await updateReminderMessage(

                    activeReminder.id,

                    {
                        message: message.trim()
                    }
                );

            setActiveReminder(response);

            setMessage(response.message);

            setSentConfirmed(false);

            await loadData();

            setSuccess("Reminder message saved.");

        } catch (requestError) {

            setError(

                getErrorMessage(

                    requestError,

                    "Unable to save reminder message."
                )
            );

        } finally {

            endAction();
        }
    }


    // Revalidate draft through the existing update API.
    // An unchanged message is not marked as edited.

    async function validateDraftForSending():

        Promise<ReminderLogResponse> {

        if (!activeReminder || !canUseDraft) {

            throw new Error("Reminder is unavailable.");
        }

        if (hasUnsavedChanges) {

            throw new Error("Save message changes first.");
        }

        const response =
            await updateReminderMessage(

                activeReminder.id,

                {
                    message: activeReminder.message
                }
            );

        setActiveReminder(response);

        setMessage(response.message);

        return response;
    }


    // Copy saved reminder message.

    async function handleCopy() {

        if (!activeReminder || !canUseDraft) {

            return;
        }

        if (!beginAction()) {

            return;
        }

        try {

            const response =
                await validateDraftForSending();

            await navigator.clipboard.writeText(
                response.message
            );

            setSuccess(

                "Message copied. Reminder has not been marked as sent."
            );

        } catch (requestError) {

            setError(

                getErrorMessage(

                    requestError,

                    "Unable to copy. Check the appointment and save any message changes."
                )
            );

        } finally {

            endAction();
        }
    }


    // Open WhatsApp with a prefilled reminder.
    // Does not send the message automatically.

    async function handleOpenWhatsApp() {

        if (!activeReminder || !canUseDraft) {

            return;
        }

        if (hasUnsavedChanges) {

            setError("Save message changes first.");

            return;
        }

        const phone = normalizePhone(

            reminderAppointment?.customerPhone ?? null
        );

        if (!phone) {

            setError(

                "Customer phone number is missing or invalid. Use the Copy Message option instead."
            );

            return;
        }

        if (!beginAction()) {

            return;
        }

        // Open synchronously to avoid popup blocking.

        const popup = window.open(
            "about:blank",
            "_blank"
        );

        if (!popup) {

            setError(

                "Popup blocked. Allow popups or copy the message manually."
            );

            endAction();

            return;
        }

        popup.opener = null;

        try {

            const response =
                await validateDraftForSending();

            const url =

                `https://wa.me/${phone}?text=` +

                encodeURIComponent(response.message);

            popup.location.href = url;

            setSuccess(

                "WhatsApp opened. Send the message manually, then mark the reminder as sent."
            );

        } catch (requestError) {

            popup.close();

            setError(

                getErrorMessage(

                    requestError,

                    "Unable to validate the reminder. Refresh and try again."
                )
            );

        } finally {

            endAction();
        }
    }


    // Mark reminder as manually sent.

    async function handleMarkSent() {

        if (

            !activeReminder ||

            !canUseDraft ||

            !sentConfirmed ||

            hasUnsavedChanges

        ) {

            return;
        }

        if (!beginAction()) {

            return;
        }

        try {

            const response =
                await markReminderSent(

                    activeReminder.id,

                    {
                        channel,

                        sentManually: true
                    }
                );

            setActiveReminder(response);

            setMessage(response.message);

            setSentConfirmed(false);

            await loadData();

            setSuccess(

                "Reminder marked as sent successfully."
            );

        } catch (requestError) {

            setError(

                getErrorMessage(

                    requestError,

                    "Unable to mark reminder as sent."
                )
            );

        } finally {

            endAction();
        }
    }


    // Discard unused reminder draft.

    async function handleDiscard() {

        if (

            !activeReminder ||

            activeReminder.status !== "DRAFT"

        ) {

            return;
        }

        const confirmed = window.confirm(

            "Discard this reminder draft? This action cannot be undone."
        );

        if (!confirmed || !beginAction()) {

            return;
        }

        try {

            const response =
                await discardReminder(
                    activeReminder.id
                );

            setActiveReminder(response);

            setMessage(response.message);

            setSentConfirmed(false);

            await loadData();

            setSuccess("Reminder draft discarded.");

        } catch (requestError) {

            setError(

                getErrorMessage(

                    requestError,

                    "Unable to discard reminder."
                )
            );

        } finally {

            endAction();
        }
    }


    const filteredLogs = logs.filter(

        log =>

            statusFilter === "ALL" ||

            log.status === statusFilter
    );


    return (

        <div className="rm-page">

            {/* Page header */}

            <Link

                to="/admin"

                className="rm-back-link"

            >

                <ArrowLeft size={18} />

                Back to Dashboard

            </Link>


            <header className="rm-header">

                <div className="rm-heading">

                    <div className="rm-heading-icon">

                        <BellRing size={28} />

                    </div>

                    <div>

                        <h1>Appointment Reminders</h1>

                        <p>

                            Generate and manage personalized
                            customer reminders.

                        </p>

                    </div>

                </div>

                <button

                    type="button"

                    className="rm-button secondary"

                    disabled={busy || loading}

                    onClick={() => {

                        if (confirmLeaveDraft()) {

                            setActiveReminder(null);

                            setMessage("");

                            setSentConfirmed(false);

                            setSuccess("");

                            void loadData();
                        }
                    }}

                >

                    <RefreshCw

                        size={17}

                        className={
                            loading ? "rm-spinner" : ""
                        }

                    />

                    Refresh

                </button>

            </header>


            {/* Statistics */}

            <div className="rm-stats-grid">

                <div className="rm-stat-card">

                    <CalendarDays size={23} />

                    <span>Upcoming Appointments</span>

                    <strong>

                        {stats?.upcomingAppointments ?? "—"}

                    </strong>

                </div>

                <div className="rm-stat-card">

                    <FileText size={23} />

                    <span>Reminder Drafts</span>

                    <strong>

                        {stats?.totalDrafts ?? "—"}

                    </strong>

                </div>

                <div className="rm-stat-card">

                    <Send size={23} />

                    <span>Marked as Sent</span>

                    <strong>

                        {stats?.totalSent ?? "—"}

                    </strong>

                </div>

                <div className="rm-stat-card">

                    <Archive size={23} />

                    <span>Discarded</span>

                    <strong>

                        {stats?.totalDiscarded ?? "—"}

                    </strong>

                </div>

            </div>


            {/* Information */}

            <div className="rm-info">

                <Info size={19} />

                <span>

                    Reminders are generated as drafts.
                    Messages must be sent manually.
                    Opening WhatsApp does not automatically
                    send a message.

                </span>

            </div>


            {/* Feedback messages */}

            {error && (

                <div className="rm-error" role="alert">

                    <AlertCircle size={19} />

                    {error}

                </div>
            )}

            {success && (

                <div className="rm-success" role="status">

                    <CheckCircle2 size={19} />

                    {success}

                </div>
            )}


            {/* Tabs */}

            <div className="rm-tabs">

                <button

                    type="button"

                    disabled={busy}

                    className={

                        activeTab === "upcoming"

                            ? "active"

                            : ""

                    }

                    onClick={() =>
                        setActiveTab("upcoming")
                    }

                >

                    <CalendarDays size={18} />

                    Upcoming Appointments

                </button>

                <button

                    type="button"

                    disabled={busy}

                    className={

                        activeTab === "history"

                            ? "active"

                            : ""

                    }

                    onClick={() =>
                        setActiveTab("history")
                    }

                >

                    <History size={18} />

                    Reminder History

                </button>

            </div>


            <div className="rm-layout">

                {/* Left panel */}

                <section className="rm-panel">

                    {activeTab === "upcoming" ? (

                        <>

                            <div className="rm-panel-header">

                                <h2>Upcoming Appointments</h2>

                                <label className="rm-window">

                                    <span>Date range</span>

                                    <select

                                        value={days}

                                        disabled={busy || loading}

                                        onChange={event => {

                                            if (!confirmLeaveDraft()) {

                                                return;
                                            }

                                            setActiveReminder(null);

                                            setMessage("");

                                            setSentConfirmed(false);

                                            setSuccess("");

                                            setDays(
                                                Number(event.target.value)
                                            );
                                        }}

                                    >

                                        <option value={1}>

                                            Today

                                        </option>

                                        <option value={2}>

                                            Today & Tomorrow

                                        </option>

                                        <option value={7}>

                                            Next 7 Days

                                        </option>

                                        <option value={30}>

                                            Next 30 Days

                                        </option>

                                    </select>

                                </label>

                            </div>


                            {loading ? (

                                <div className="rm-empty">

                                    <LoaderCircle

                                        size={28}

                                        className="rm-spinner"

                                    />

                                    Loading appointments...

                                </div>

                            ) : appointments.length === 0 ? (

                                <div className="rm-empty">

                                    <CalendarDays size={34} />

                                    <h3>

                                        No upcoming appointments

                                    </h3>

                                    <p>

                                        No confirmed appointments
                                        found for this date range.

                                    </p>

                                </div>

                            ) : (

                                <div className="rm-appointment-list">

                                    {appointments.map(appointment => (

                                        <button

                                            type="button"

                                            key={appointment.appointmentId}

                                            disabled={busy}

                                            className={

                                                `rm-appointment-card ${

                                                    selectedAppointmentId
                                                        === appointment.appointmentId

                                                        ? "selected"

                                                        : ""

                                                }`

                                            }

                                            onClick={() =>

                                                handleSelectAppointment(
                                                    appointment
                                                )

                                            }

                                        >

                                            <div className="rm-customer-row">

                                                <UserRound size={20} />

                                                <strong>

                                                    {appointment.customerName}

                                                </strong>

                                            </div>

                                            <div className="rm-detail">

                                                <Scissors size={15} />

                                                {appointment.serviceName}

                                                {" · "}

                                                {appointment.stylistName}

                                            </div>

                                            <div className="rm-detail">

                                                <Clock size={15} />

                                                {formatDateTime(
                                                    appointment.startTime
                                                )}

                                                {" IST"}

                                            </div>

                                            <div className="rm-appointment-status">

                                                {appointment.reminderMarkedSent && (

                                                    <span className="rm-status sent">

                                                        Marked Sent

                                                    </span>
                                                )}

                                                {appointment.draftExists && (

                                                    <span className="rm-status draft">

                                                        Draft Available

                                                    </span>
                                                )}

                                                {!appointment.draftExists &&

                                                    !appointment.reminderMarkedSent && (

                                                        <span className="rm-status neutral">

                                                            No Reminder

                                                        </span>
                                                    )}

                                            </div>

                                        </button>
                                    ))}

                                </div>
                            )}

                        </>

                    ) : (

                        <>

                            <div className="rm-panel-header">

                                <h2>Reminder History</h2>

                                <label className="rm-window">

                                    <span>Status</span>

                                    <select

                                        value={statusFilter}

                                        onChange={event =>

                                            setStatusFilter(

                                                event.target.value as

                                                    "ALL" | ReminderStatus
                                            )
                                        }

                                    >

                                        <option value="ALL">

                                            All Statuses

                                        </option>

                                        <option value="DRAFT">

                                            Drafts

                                        </option>

                                        <option value="SENT">

                                            Sent

                                        </option>

                                        <option value="DISCARDED">

                                            Discarded

                                        </option>

                                    </select>

                                </label>

                            </div>


                            {loading ? (

                                <div className="rm-empty">

                                    <LoaderCircle

                                        size={28}

                                        className="rm-spinner"

                                    />

                                    Loading reminder history...

                                </div>

                            ) : filteredLogs.length === 0 ? (

                                <div className="rm-empty">

                                    <History size={34} />

                                    <h3>No reminder records</h3>

                                    <p>

                                        Generated reminders will
                                        appear here.

                                    </p>

                                </div>

                            ) : (

                                <div className="rm-appointment-list">

                                    {filteredLogs.map(log => (

                                        <button

                                            type="button"

                                            key={log.id}

                                            disabled={busy}

                                            className={

                                                `rm-appointment-card ${

                                                    activeReminder?.id === log.id

                                                        ? "selected"

                                                        : ""

                                                }`

                                            }

                                            onClick={() =>

                                                handleOpenReminder(log)

                                            }

                                        >

                                            <div className="rm-history-heading">

                                                <strong>

                                                    {log.customerName}

                                                </strong>

                                                <span

                                                    className={

                                                        `rm-status ${log.status.toLowerCase()}`

                                                    }

                                                >

                                                    {log.status}

                                                </span>

                                            </div>

                                            <div className="rm-detail">

                                                {log.serviceName}

                                                {" · "}

                                                {log.language}

                                            </div>

                                            <div className="rm-detail">

                                                {formatDateTime(
                                                    log.appointmentStartTime
                                                )}

                                            </div>

                                            <p className="rm-message-preview">

                                                {log.message}

                                            </p>

                                        </button>
                                    ))}

                                </div>
                            )}

                        </>
                    )}

                </section>


                {/* Right panel */}

                <section className="rm-panel">

                    <div className="rm-panel-header">

                        <h2>

                            <Sparkles size={21} />

                            Reminder Workspace

                        </h2>

                    </div>


                    {!selectedAppointment &&

                        !activeReminder ? (

                        <div className="rm-empty">

                            <BellRing size={38} />

                            <h3>Select an appointment</h3>

                            <p>

                                Choose an upcoming appointment
                                or open an existing reminder.

                            </p>

                        </div>

                    ) : (

                        <>

                            {selectedAppointment && (

                                <div className="rm-selected-details">

                                    <h3>

                                        {selectedAppointment.customerName}

                                    </h3>

                                    <p>

                                        {selectedAppointment.serviceName}

                                        {" with "}

                                        {selectedAppointment.stylistName}

                                    </p>

                                    <p>

                                        {formatDateTime(
                                            selectedAppointment.startTime
                                        )}

                                        {" IST"}

                                    </p>

                                    <p>

                                        Phone:{" "}

                                        {selectedAppointment.customerPhone ||

                                            "Not provided"}

                                    </p>

                                    {selectedAppointment.reminderMarkedSent && (

                                        <div className="rm-warning">

                                            A reminder has already
                                            been marked as sent for
                                            this appointment.

                                        </div>
                                    )}

                                </div>
                            )}


                            {/* Generation preferences */}

                            {selectedAppointment && (

                                <div className="rm-generation">

                                    <div className="rm-form-grid">

                                        <label className="rm-field">

                                            <span>Language</span>

                                            <select

                                                value={language}

                                                disabled={busy || loading}

                                                onChange={event => {
    setLanguage(event.target.value as ReminderLanguage);
}}

                                            >

                                                <option value="ENGLISH">

                                                    English

                                                </option>

                                                <option value="HINDI">

                                                    Hindi

                                                </option>

                                                <option value="HINGLISH">

                                                    Hinglish

                                                </option>

                                            </select>

                                        </label>


                                        <label className="rm-field">

                                            <span>Channel</span>

                                            <select

                                                value={channel}

                                                disabled={busy || loading}

                 onChange={event => {
    setChannel(event.target.value as ReminderChannel);
    setSentConfirmed(false);
}}

                                            >

                                                <option value="WHATSAPP">

                                                    WhatsApp

                                                </option>

                                                <option value="SMS">

                                                    SMS

                                                </option>

                                                <option value="EMAIL">

                                                    Email

                                                </option>

                                                <option value="OTHER">

                                                    Other

                                                </option>

                                            </select>

                                        </label>

                                    </div>


                                    <button

                                        type="button"

                                        className="rm-button primary full"

                                        disabled={busy || loading}

                                        onClick={() => {

                                            if (

                                                selectedAppointment.reminderMarkedSent &&

                                                !window.confirm(

                                                    "A reminder was already marked as sent. Generate another draft?"

                                                )

                                            ) {

                                                return;
                                            }

                                            void handleGenerate();
                                        }}

                                    >

                                        {busy ? (

                                            <LoaderCircle

                                                size={18}

                                                className="rm-spinner"

                                            />

                                        ) : (

                                            <Sparkles size={18} />

                                        )}

                                        Generate AI Reminder

                                    </button>

                                </div>
                            )}


                            {/* Generated reminder editor */}

                            {activeReminder && (

                                <div className="rm-editor">

                                    <div className="rm-editor-header">

                                        <h3>Reminder Message</h3>

                                        <span

                                            className={

                                                `rm-status ${activeReminder.status.toLowerCase()}`

                                            }

                                        >

                                            {activeReminder.status}

                                        </span>

                                    </div>

                                    <p className="rm-muted">

                                        {activeReminder.aiGenerated

                                            ? "AI-generated reminder"

                                            : "Template-based reminder"}

                                        {" · "}

                                        {activeReminder.language}

                                        {activeReminder.manuallyEdited &&

                                            " · Manually edited"}

                                    </p>

                                    <div className="rm-reminder-details">

                                        <strong>

                                            {activeReminder.customerName}

                                        </strong>

                                        <span>

                                            {activeReminder.serviceName}

                                            {" · "}

                                            {activeReminder.stylistName}

                                        </span>

                                        <span>

                                            {formatDateTime(

                                                activeReminder.appointmentStartTime

                                            )}

                                            {" IST"}

                                        </span>

                                    </div>


                                    {activeReminder.status === "DRAFT" &&

                                        !reminderMatchesAppointment && (

                                            <div className="rm-warning">

                                                This draft does not match
                                                an upcoming appointment in
                                                the selected date range.

                                                Change the date range or
                                                discard the draft if the
                                                appointment has changed.

                                            </div>
                                        )}


                                    <label className="rm-field">

                                        <span>Message</span>

                                        <textarea

                                            value={message}

                                            rows={8}

                                            maxLength={2000}

                                            readOnly={

                                                !canUseDraft || busy

                                            }

                                            onChange={event => {

                                                setMessage(
                                                    event.target.value
                                                );

                                                setSentConfirmed(false);
                                            }}

                                        />

                                    </label>

                                    <div className="rm-character-count">

                                        {message.length}/2000 characters

                                    </div>


                                    {activeReminder.status === "DRAFT" && (

                                        <>

                                            <div className="rm-action-grid">

                                                <button

                                                    type="button"

                                                    className="rm-button secondary"

                                                    disabled={

                                                        busy ||

                                                        !canUseDraft ||

                                                        !hasUnsavedChanges ||

                                                        !message.trim()

                                                    }

                                                    onClick={() =>

                                                        void handleSaveMessage()

                                                    }

                                                >

                                                    <Save size={17} />

                                                    Save Changes

                                                </button>


                                                <button

                                                    type="button"

                                                    className="rm-button secondary"

                                                    disabled={

                                                        busy ||

                                                        !canUseDraft ||

                                                        hasUnsavedChanges

                                                    }

                                                    onClick={() =>

                                                        void handleCopy()

                                                    }

                                                >

                                                    <Copy size={17} />

                                                    Copy Message

                                                </button>

                                            </div>


                                            {hasUnsavedChanges && (

                                                <p className="rm-warning">

                                                    Save your changes before
                                                    copying or sending the
                                                    reminder.

                                                </p>
                                            )}


                                            {channel === "WHATSAPP" && (

                                                <button

                                                    type="button"

                                                    className="rm-button whatsapp full"

                                                    disabled={

                                                        busy ||

                                                        !canUseDraft ||

                                                        hasUnsavedChanges

                                                    }

                                                    onClick={() =>

                                                        void handleOpenWhatsApp()

                                                    }

                                                >

                                                    <MessageCircle size={19} />

                                                    Open WhatsApp

                                                </button>
                                            )}


                                            <div className="rm-confirm-box">

                                                <label className="rm-checkbox">

                                                    <input

                                                        type="checkbox"

                                                        checked={sentConfirmed}

                                                        disabled={

                                                            busy ||

                                                            !canUseDraft ||

                                                            hasUnsavedChanges

                                                        }

                                                        onChange={event =>

                                                            setSentConfirmed(

                                                                event.target.checked
                                                            )
                                                        }

                                                    />

                                                    <span>

                                                        I have manually sent
                                                        this reminder to the
                                                        customer using {channel}.

                                                    </span>

                                                </label>

                                                <button

                                                    type="button"

                                                    className="rm-button sent-button full"

                                                    disabled={

                                                        busy ||

                                                        !canUseDraft ||

                                                        !sentConfirmed ||

                                                        hasUnsavedChanges

                                                    }

                                                    onClick={() =>

                                                        void handleMarkSent()

                                                    }

                                                >

                                                    <CheckCircle2 size={18} />

                                                    Mark as Sent

                                                </button>

                                            </div>


                                            <button

                                                type="button"

                                                className="rm-button danger full"

                                                disabled={busy || loading}

                                                onClick={() =>

                                                    void handleDiscard()

                                                }

                                            >

                                                <Trash2 size={17} />

                                                Discard Draft

                                            </button>

                                        </>
                                    )}


                                    {activeReminder.status === "SENT" && (

                                        <div className="rm-sent-details">

                                            <CheckCircle2 size={21} />

                                            <div>

                                                <strong>

                                                    Manually marked as sent

                                                </strong>

                                                <p>

                                                    Channel:{" "}

                                                    {activeReminder.channel}

                                                </p>

                                                {activeReminder.sentAt && (

                                                    <p>

                                                        Sent at:{" "}

                                                        {formatDateTime(

                                                            activeReminder.sentAt

                                                        )}

                                                        {" IST"}

                                                    </p>
                                                )}

                                                <p>

                                                    Recorded by:{" "}

                                                    {activeReminder.sentBy}

                                                </p>

                                            </div>

                                        </div>
                                    )}


                                    {activeReminder.status === "DISCARDED" && (

                                        <div className="rm-info">

                                            <Archive size={19} />

                                            This reminder has been discarded
                                            and is retained for history.

                                        </div>
                                    )}


                                    <div className="rm-log-footer">

                                        Created:{" "}

                                        {formatDateTime(
                                            activeReminder.createdAt
                                        )}

                                        {" IST"}

                                    </div>

                                </div>
                            )}

                        </>
                    )}

                </section>

            </div>

        </div>
    );
}