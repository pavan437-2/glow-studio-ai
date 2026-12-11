import {

    useCallback,

    useEffect,

    useRef,

    useState

} from "react";

import axios from "axios";

import {

    Sparkles,

    CalendarDays,

    IndianRupee,

    Users,

    Headset,

    RefreshCw,

    LoaderCircle,

    AlertCircle,

    Clock,

    CheckCircle2,

    Info,

    Copy,

    TrendingUp

} from "lucide-react";

import { Link } from "react-router-dom";

import {

    getMorningBriefingStats,

    generateMorningBriefing

} from "../services/morningBriefingService";

import type {

    MorningBriefingStats,

    MorningBriefingResponse

} from "../types/morningBriefing";

import "./MorningBriefing.css";


// Format revenue in Indian currency.

function formatCurrency(value: number): string {

    return new Intl.NumberFormat("en-IN", {

        style: "currency",

        currency: "INR",

        maximumFractionDigits: 2

    }).format(value);
}


// Format salon date.

function formatDate(value: string): string {

    return new Intl.DateTimeFormat("en-IN", {

        weekday: "long",

        day: "numeric",

        month: "long",

        year: "numeric",

        timeZone: "Asia/Kolkata"

    }).format(
        new Date(`${value}T00:00:00+05:30`)
    );
}


// Format duration.

function formatDuration(minutes: number): string {

    const hours = Math.floor(minutes / 60);

    const remaining = minutes % 60;

    if (hours === 0) {

        return `${remaining} min`;
    }

    if (remaining === 0) {

        return `${hours} hr`;
    }

    return `${hours} hr ${remaining} min`;
}


// Format generation time.

function formatGeneratedTime(value: string): string {

    return new Intl.DateTimeFormat("en-IN", {

        day: "numeric",

        month: "short",

        hour: "numeric",

        minute: "2-digit",

        timeZone: "Asia/Kolkata"

    }).format(new Date(value));
}


// Handle API errors.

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

            return "You do not have permission to access this feature.";
        }

        if (status === 429) {

            return "The AI assistant is busy. Please try again later.";
        }

        if (error.code === "ECONNABORTED") {

            return "The request timed out. Please try again.";
        }

        if (!error.response) {

            return "Unable to connect to the backend.";
        }
    }

    return fallback;
}


export default function MorningBriefing() {

    const [stats, setStats] =
        useState<MorningBriefingStats | null>(null);

    const [briefing, setBriefing] =
        useState<MorningBriefingResponse | null>(null);

    const [loading, setLoading] =
        useState(true);

    const [generating, setGenerating] =
        useState(false);

    const [statsError, setStatsError] =
        useState("");

    const [generationError, setGenerationError] =
        useState("");

    const [copyMessage, setCopyMessage] =
        useState("");

    const statsController =
        useRef<AbortController | null>(null);

    const generationController =
        useRef<AbortController | null>(null);

    const generationLock =
        useRef(false);


    // 1. Load daily statistics.

    const loadStats = useCallback(async () => {

        if (generationLock.current) {

            return;
        }

        statsController.current?.abort();

        const controller =
            new AbortController();

        statsController.current = controller;

        setLoading(true);

        setStatsError("");

        setGenerationError("");

        setCopyMessage("");

        try {

            const response =
                await getMorningBriefingStats(
                    controller.signal
                );

            if (!controller.signal.aborted) {

                setStats(response);

                // Clear old summary because the
                // statistics have been refreshed.

                setBriefing(null);
            }

        } catch (error) {

            if (!controller.signal.aborted) {

                setStatsError(

                    getErrorMessage(

                        error,

                        "Unable to load morning briefing statistics."
                    )
                );
            }

        } finally {

            if (!controller.signal.aborted) {

                setLoading(false);
            }
        }

    }, []);


    // 2. Load automatically when dashboard opens.

    // 2. Load automatically when dashboard opens.

useEffect(() => {

    const statsControllerRef = statsController;

    const generationControllerRef = generationController;

    const timer = window.setTimeout(() => {

        void loadStats();

    }, 0);

    return () => {

        window.clearTimeout(timer);

        statsControllerRef.current?.abort();

        generationControllerRef.current?.abort();
    };

}, [loadStats]);

    // 3. Generate AI briefing.

    async function handleGenerateBriefing() {

        if (

            generationLock.current ||

            loading

        ) {

            return;
        }

        generationLock.current = true;

        const controller =
            new AbortController();

        generationController.current =
            controller;

        setGenerating(true);

        setGenerationError("");

        setCopyMessage("");

        try {

            const response =
                await generateMorningBriefing(
                    controller.signal
                );

            if (!controller.signal.aborted) {

                setStats(response.stats);

                setBriefing(response);

                setStatsError("");
            }

        } catch (error) {

            if (!controller.signal.aborted) {

                setGenerationError(

                    getErrorMessage(

                        error,

                        "Unable to generate the morning briefing."
                    )
                );
            }

        } finally {

            generationLock.current = false;

            if (!controller.signal.aborted) {

                setGenerating(false);
            }
        }
    }


    // 4. Copy generated briefing.

    async function handleCopyBriefing() {

        if (!briefing) {

            return;
        }

        try {

            await navigator.clipboard.writeText(
                briefing.summary
            );

            setCopyMessage(
                "Briefing copied successfully."
            );

        } catch {

            setCopyMessage(
                "Unable to copy. Please select and copy the text manually."
            );
        }
    }


    // 5. Initial loading state.

    if (loading && !stats) {

        return (

            <section className="mb-container">

                <div className="mb-loading">

                    <LoaderCircle
                        className="mb-spinner"
                        size={30}
                    />

                    <p>
                        Loading today's salon statistics...
                    </p>

                </div>

            </section>
        );
    }


    // 6. Initial error state.

    if (!stats) {

        return (

            <section className="mb-container">

                <div className="mb-empty">

                    <AlertCircle size={30} />

                    <p role="alert">
                        {statsError ||
                            "Morning briefing is unavailable."}
                    </p>

                    <button

                        type="button"

                        className="mb-secondary-button"

                        onClick={() => void loadStats()}

                    >

                        Try Again

                    </button>

                </div>

            </section>
        );
    }


    const appointmentStatuses = [

        {
            label: "Confirmed",
            value: stats.confirmedAppointments,
            color: "confirmed"
        },

        {
            label: "Completed",
            value: stats.completedAppointments,
            color: "completed"
        },

        {
            label: "Cancelled",
            value: stats.cancelledAppointments,
            color: "cancelled"
        },

        {
            label: "No Show",
            value: stats.noShowAppointments,
            color: "no-show"
        }
    ];


    return (

        <section className="mb-container">

            {/* Header */}

            <div className="mb-header">

                <div className="mb-heading">

                    <div className="mb-heading-icon">

                        <Sparkles size={26} />

                    </div>

                    <div>

                        <h2>AI Morning Briefing</h2>

                        <p>
                            {formatDate(stats.date)}
                        </p>

                    </div>

                </div>

                <button

                    type="button"

                    className="mb-secondary-button"

                    disabled={loading || generating}

                    onClick={() => void loadStats()}

                >

                    <RefreshCw

                        size={17}

                        className={
                            loading ? "mb-spinner" : ""
                        }

                    />

                    Refresh

                </button>

            </div>


            {/* Statistics error */}

            {statsError && (

                <div className="mb-error" role="alert">

                    <AlertCircle size={18} />

                    <span>

                        {statsError}

                        {" Showing previously loaded statistics."}

                    </span>

                </div>
            )}


            {/* Salon closure */}

            {stats.salonClosed && (

                <div className="mb-warning">

                    <Info size={20} />

                    <div>

                        <strong>
                            Salon is closed today
                        </strong>

                        <p>

                            {stats.closureReason ||
                                "Salon-wide holiday"}

                        </p>

                    </div>

                </div>
            )}


            {/* Main statistics */}

            <div className="mb-stats-grid">

                <div className="mb-stat-card">

                    <div className="mb-stat-icon purple">

                        <CalendarDays size={22} />

                    </div>

                    <span>Total Appointments</span>

                    <strong>
                        {stats.totalAppointments}
                    </strong>

                </div>


                <div className="mb-stat-card">

                    <div className="mb-stat-icon green">

                        <IndianRupee size={22} />

                    </div>

                    <span>Expected Revenue</span>

                    <strong>

                        {formatCurrency(
                            stats.expectedRevenue
                        )}

                    </strong>

                    <small>
                        Not collected payments
                    </small>

                </div>


                <div className="mb-stat-card">

                    <div className="mb-stat-icon blue">

                        <Users size={22} />

                    </div>

                    <span>Working Stylists</span>

                    <strong>

                        {stats.workingStylists}

                        {" / "}

                        {stats.totalStylists}

                    </strong>

                </div>


                <Link

                    to="/admin/handovers"

                    className="mb-stat-card mb-stat-link"

                >

                    <div className="mb-stat-icon orange">

                        <Headset size={22} />

                    </div>

                    <span>Pending Handovers</span>

                    <strong>
                        {stats.pendingHandovers}
                    </strong>

                    <small>
                        View customer requests
                    </small>

                </Link>

            </div>


            {/* Appointment status */}

            <div className="mb-section">

                <h3>Today's Appointment Status</h3>

                {stats.totalAppointments > 0 && (

                    <div

                        className="mb-status-bar"

                        aria-hidden="true"

                    >

                        {appointmentStatuses.map(status => (

                            <div

                                key={status.label}

                                className={
                                    `mb-status-segment ${status.color}`
                                }

                                style={{
                                    flexGrow: status.value,
                                    flexBasis: 0
                                }}

                            />

                        ))}

                    </div>
                )}

                <div className="mb-status-grid">

                    {appointmentStatuses.map(status => (

                        <div

                            className="mb-status-item"

                            key={status.label}

                        >

                            <span

                                className={
                                    `mb-status-dot ${status.color}`
                                }

                            />

                            <span>{status.label}</span>

                            <strong>{status.value}</strong>

                        </div>

                    ))}

                </div>

            </div>


            {/* Additional operational information */}

            <div className="mb-insights-grid">

                <div className="mb-insight">

                    <TrendingUp size={22} />

                    <div>

                        <span>Busiest Stylist</span>

                        <strong>

                            {stats.busiestStylist ||
                                "No booked workload"}

                        </strong>

                    </div>

                </div>

                <div className="mb-insight">

                    <Clock size={22} />

                    <div>

                        <span>
                            Remaining Available Capacity
                        </span>

                        <strong>

                            {formatDuration(
                                stats.availableSlotUnits * 15
                            )}

                        </strong>

                        <small>

                            Across all listed stylists

                        </small>

                    </div>

                </div>

            </div>


            {/* Stylist workload */}

            <div className="mb-section">

                <div className="mb-section-heading">

                    <h3>Stylist Workload</h3>

                    <Link to="/admin/day-view">

                        View Calendar

                    </Link>

                </div>

                {stats.stylists.length === 0 ? (

                    <p className="mb-muted">

                        No stylists are currently listed.

                    </p>

                ) : (

                    <div className="mb-stylist-list">

                        {stats.stylists.map(stylist => {

                            const totalMinutes =

                                stylist.bookedMinutes +

                                stylist.availableMinutes;

                            const bookedPercentage =

                                totalMinutes > 0

                                    ? (

                                        stylist.bookedMinutes /

                                        totalMinutes

                                    ) * 100

                                    : 0;


                            return (

                                <div

                                    key={stylist.stylistId}

                                    className="mb-stylist-row"

                                >

                                    <div className="mb-stylist-heading">

                                        <strong>

                                            {stylist.stylistName}

                                        </strong>

                                        <span

                                            className={

                                                stylist.workingToday

                                                    ? "mb-working"

                                                    : "mb-unavailable"

                                            }

                                        >

                                            {stylist.workingToday

                                                ? "Working Today"

                                                : stylist.availabilityStatus}

                                        </span>

                                    </div>

                                    <div className="mb-stylist-details">

                                        <span>

                                            {stylist.totalAppointments}

                                            {" appointments"}

                                        </span>

                                        <span>

                                            {formatDuration(
                                                stylist.bookedMinutes
                                            )}

                                            {" booked"}

                                        </span>

                                        <span>

                                            {formatDuration(
                                                stylist.availableMinutes
                                            )}

                                            {" available"}

                                        </span>

                                    </div>

                                    {totalMinutes > 0 && (

                                        <div

                                            className="mb-workload-bar"

                                            aria-hidden="true"

                                        >

                                            <div

                                                className="mb-workload-fill"

                                                style={{

                                                    width:
                                                        `${bookedPercentage}%`

                                                }}

                                            />

                                        </div>
                                    )}

                                </div>
                            );
                        })}

                    </div>
                )}

            </div>


            {/* AI briefing generation */}

            <div className="mb-ai-section">

                <div className="mb-ai-heading">

                    <Sparkles size={23} />

                    <div>

                        <h3>AI Daily Summary</h3>

                        <p>

                            Generate a summary and recommended
                            actions based on today's salon data.

                        </p>

                    </div>

                </div>


                <button

                    type="button"

                    className="mb-generate-button"

                    disabled={generating || loading}

                    onClick={() =>
                        void handleGenerateBriefing()
                    }

                >

                    {generating ? (

                        <>

                            <LoaderCircle

                                size={19}

                                className="mb-spinner"

                            />

                            Generating Briefing...

                        </>

                    ) : (

                        <>

                            <Sparkles size={19} />

                            {briefing

                                ? "Regenerate AI Briefing"

                                : "Generate AI Briefing"}

                        </>
                    )}

                </button>


                {generationError && (

                    <div className="mb-error" role="alert">

                        <AlertCircle size={18} />

                        {generationError}

                    </div>
                )}


                {briefing && (

                    <div className="mb-result">

                        <div className="mb-result-header">

                            <span

                                className={

                                    briefing.aiGenerated

                                        ? "mb-ai-status"

                                        : "mb-fallback-status"

                                }

                            >

                                {briefing.aiGenerated ? (

                                    <>

                                        <CheckCircle2 size={16} />

                                        AI Generated

                                    </>

                                ) : (

                                    <>

                                        <Info size={16} />

                                        Database Summary

                                    </>
                                )}

                            </span>

                            <button

                                type="button"

                                className="mb-secondary-button"

                                onClick={() =>
                                    void handleCopyBriefing()
                                }

                            >

                                <Copy size={16} />

                                Copy

                            </button>

                        </div>


                        {!briefing.aiGenerated && (

                            <p className="mb-fallback-message">

                                {briefing.message}

                            </p>
                        )}


                        <div className="mb-summary-text">

                            {briefing.summary}

                        </div>


                        <div className="mb-result-footer">

                            <span>

                                Generated:{" "}

                                {formatGeneratedTime(
                                    briefing.generatedAt
                                )}

                                {" IST"}

                            </span>

                            <span role="status">

                                {copyMessage}

                            </span>

                        </div>

                    </div>
                )}

            </div>

        </section>
    );
}