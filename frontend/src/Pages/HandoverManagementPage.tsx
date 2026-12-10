import {
    useCallback,
    useEffect,
    useRef,
    useState,
} from "react";

import type { SubmitEvent } from "react";

import { Link } from "react-router-dom";

import axios from "axios";

import {
    Headset,
    Users,
    Clock,
    CheckCircle2,
    LoaderCircle,
    RefreshCw,
    Search,
    Phone,
    Mail,
    User,
    CalendarDays,
    MessageSquare,
    AlertCircle,
    ArrowLeft,
    ChevronRight,
    Save,
    X,
} from "lucide-react";

import {
    getHandovers,
    getHandover,
    getHandoverStats,
    updateHandoverStatus,
} from "../services/handoverService";

import type {
    HandoverResponse,
    HandoverStatus,
    HandoverStatsResponse,
} from "../types/handover";

import "./HandoverManagementPage.css";

type StatusFilter = "ALL" | HandoverStatus;

// Format backend enum values.

function formatLabel(value: string): string {
    return value
        .toLowerCase()
        .replaceAll("_", " ")
        .replace(/^./, (character) =>
            character.toUpperCase(),
        );
}

// Format dates in Indian Standard Time.

function formatDateTime(
    value: string | null,
): string {
    if (!value) {
        return "Not available";
    }

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
        return "Invalid date";
    }

    return new Intl.DateTimeFormat("en-IN", {
        dateStyle: "medium",
        timeStyle: "short",
        timeZone: "Asia/Kolkata",
    }).format(date);
}

// Handle API errors.

function getErrorMessage(
    error: unknown,
): string {
    if (axios.isAxiosError(error)) {
        const status = error.response?.status;

        if (status === 409) {
            return (
                "This request may have been updated " +
                "by another staff member. " +
                "Refresh the dashboard before continuing."
            );
        }

        if (status === 404) {
            return "The support request could not be found.";
        }

        if (status === 401 || status === 403) {
            return "You are not authorized to perform this operation.";
        }

        if (!error.response) {
            return (
                "Unable to connect to the server. " +
                "Please check your connection."
            );
        }

        const data = error.response.data;

        if (typeof data?.detail === "string") {
            return data.detail;
        }

        if (typeof data?.message === "string") {
            return data.message;
        }
    }

    return "Something went wrong. Please try again.";
}

// Determine valid status transitions.

function getAllowedStatuses(
    currentStatus: HandoverStatus,
): HandoverStatus[] {
    switch (currentStatus) {
        case "OPEN":
            return [
                "OPEN",
                "IN_PROGRESS",
                "RESOLVED",
            ];

        case "IN_PROGRESS":
            return [
                "IN_PROGRESS",
                "RESOLVED",
            ];

        case "RESOLVED":
            return ["RESOLVED"];
    }
}

export default function HandoverManagementPage() {
    const [requests, setRequests] =
        useState<HandoverResponse[]>([]);

    const [stats, setStats] =
        useState<HandoverStatsResponse | null>(null);

    const [statusFilter, setStatusFilter] =
        useState<StatusFilter>("ALL");

    const [search, setSearch] =
        useState("");

    const [selectedRequest, setSelectedRequest] =
        useState<HandoverResponse | null>(null);

    const [updatedStatus, setUpdatedStatus] =
        useState<HandoverStatus>("OPEN");

    const [assignedTo, setAssignedTo] =
        useState("");

    const [staffNotes, setStaffNotes] =
        useState("");

    const [loading, setLoading] =
        useState(true);

    const [loadingDetails, setLoadingDetails] =
        useState(false);

    const [saving, setSaving] =
        useState(false);

    const [error, setError] =
        useState("");

    const [notice, setNotice] =
        useState("");

    const [requiresRefresh, setRequiresRefresh] =
        useState(false);

    const operationLock = useRef(false);

    const loadSequence = useRef(0);

    // Load requests and dashboard statistics.

    const loadDashboard = useCallback(
        async (filter: StatusFilter) => {
            const sequence = ++loadSequence.current;

            setLoading(true);

            setError("");

            try {
                const [requestData, statsData] =
                    await Promise.all([
                        getHandovers(
                            filter === "ALL"
                                ? undefined
                                : filter,
                        ),

                        getHandoverStats(),
                    ]);

                // Ignore outdated responses.

                if (sequence !== loadSequence.current) {
                    return;
                }

                setRequests(requestData);

                setStats(statsData);
            } catch (requestError) {
                if (sequence !== loadSequence.current) {
                    return;
                }

                setError(
                    getErrorMessage(requestError),
                );
            } finally {
                if (sequence === loadSequence.current) {
                    setLoading(false);
                }
            }
        },
        [],
    );

    // Load data when the status filter changes.

   useEffect(() => {
    const sequenceRef = loadSequence;

    const timer = window.setTimeout(() => {
        void loadDashboard(statusFilter);
    }, 0);

    return () => {
        window.clearTimeout(timer);

        sequenceRef.current++;
    };
}, [statusFilter, loadDashboard]);

    // Initialize request editing fields.

    function populateRequest(
        request: HandoverResponse,
    ) {
        setSelectedRequest(request);

        setUpdatedStatus(request.status);

        setAssignedTo(request.assignedTo ?? "");

        setStaffNotes(request.staffNotes ?? "");

        setRequiresRefresh(false);
    }

    // Open an individual support request.

    async function openRequest(
        requestId: string,
    ) {
        if (operationLock.current) {
            return;
        }

        operationLock.current = true;

        setLoadingDetails(true);

        setError("");

        setNotice("");

        try {
            const request =
                await getHandover(requestId);

            populateRequest(request);
        } catch (requestError) {
            setError(
                getErrorMessage(requestError),
            );
        } finally {
            setLoadingDetails(false);

            operationLock.current = false;
        }
    }

    // Close the request details panel.

    function closeRequest() {
        if (operationLock.current) {
            return;
        }

        setSelectedRequest(null);

        setAssignedTo("");

        setStaffNotes("");

        setUpdatedStatus("OPEN");

        setRequiresRefresh(false);
    }

    // Save updated support request details.

    async function handleSave(
        event: SubmitEvent<HTMLFormElement>,
    ) {
        event.preventDefault();

        if (
            !selectedRequest ||
            operationLock.current ||
            requiresRefresh ||
            selectedRequest.status === "RESOLVED"
        ) {
            return;
        }

        setError("");

        setNotice("");

        const assignment = assignedTo.trim();

        const notes = staffNotes.trim();

        const allowedStatuses =
            getAllowedStatuses(
                selectedRequest.status,
            );

        // Validate status transition.

        if (!allowedStatuses.includes(updatedStatus)) {
            setError(
                "This status transition is not allowed.",
            );

            return;
        }

        // Assignment is required for active work.

        if (
            updatedStatus === "IN_PROGRESS" &&
            !assignment
        ) {
            setError(
                "Assign a staff member before marking " +
                "the request as in progress.",
            );

            return;
        }

        if (assignment.length > 100) {
            setError(
                "Staff name cannot exceed 100 characters.",
            );

            return;
        }

        if (notes.length > 2000) {
            setError(
                "Staff notes cannot exceed 2000 characters.",
            );

            return;
        }

        // Confirm irreversible resolution.

        if (updatedStatus === "RESOLVED") {
            const confirmed = window.confirm(
                "Mark this support request as resolved? " +
                "Resolved requests cannot be reopened.",
            );

            if (!confirmed) {
                return;
            }
        }

        operationLock.current = true;

        setSaving(true);

        try {
            const response =
                await updateHandoverStatus(
                    selectedRequest.id,
                    {
                        status: updatedStatus,

                        assignedTo: assignment,

                        staffNotes: notes,
                    },
                );

            // Update details using server response.

            populateRequest(response);

            setNotice(
                "Support request updated successfully.",
            );

            // Refresh request list and statistics.

            await loadDashboard(statusFilter);
        } catch (requestError) {
            setError(
                getErrorMessage(requestError),
            );

            // Do not blindly repeat uncertain updates.

            if (
                !axios.isAxiosError(requestError) ||
                !requestError.response ||
                requestError.response.status === 409 ||
                requestError.response.status >= 500
            ) {
                setRequiresRefresh(true);
            }
        } finally {
            setSaving(false);

            operationLock.current = false;
        }
    }

    // Filter the retrieved requests locally.

    const searchText = search.trim().toLowerCase();

    const filteredRequests = requests.filter(
        (request) => {
            if (!searchText) {
                return true;
            }

            return [
                request.id,

                request.customerName,

                request.customerPhone,

                request.customerEmail ?? "",

                request.summary,

                formatLabel(request.reason),

                request.assignedTo ?? "",
            ].some((value) =>
                value.toLowerCase().includes(searchText),
            );
        },
    );

    const controlsDisabled =
        saving || loadingDetails;

    const resolved =
        selectedRequest?.status === "RESOLVED";

    return (
        <main className="hm-page">

            {/* Navigation */}

            <Link
                to="/admin"
                className="hm-back-link"
            >
                <ArrowLeft size={18} />

                Back to Admin Dashboard
            </Link>

            {/* Page Header */}

            <header className="hm-header">
                <div className="hm-heading">
                    <div className="hm-heading-icon">
                        <Headset size={30} />
                    </div>

                    <div>
                        <h1>Human Handover</h1>

                        <p>
                            Manage customer assistance
                            requests and staff follow-ups.
                        </p>
                    </div>
                </div>

                <button
                    type="button"
                    className="hm-secondary-button"
                    disabled={
                        loading || controlsDisabled
                    }
                    onClick={() =>
                        void loadDashboard(statusFilter)
                    }
                >
                    <RefreshCw
                        size={17}
                        className={
                            loading
                                ? "hm-spinner"
                                : ""
                        }
                    />

                    Refresh
                </button>
            </header>

            {/* Error Message */}

            {error && (
                <div
                    className="hm-error"
                    role="alert"
                >
                    <AlertCircle size={20} />

                    <span>{error}</span>
                </div>
            )}

            {/* Success Message */}

            {notice && (
                <div
                    className="hm-notice"
                    role="status"
                >
                    <CheckCircle2 size={20} />

                    <span>{notice}</span>
                </div>
            )}

            {/* Statistics */}

            <section className="hm-stats-grid">
                <article className="hm-stat-card">
                    <div className="hm-stat-top">
                        <span>Total Requests</span>

                        <Users size={21} />
                    </div>

                    <strong>
                        {stats?.total ?? "—"}
                    </strong>

                    <small>All support requests</small>
                </article>

                <article className="hm-stat-card hm-stat-open">
                    <div className="hm-stat-top">
                        <span>Open</span>

                        <Clock size={21} />
                    </div>

                    <strong>
                        {stats?.open ?? "—"}
                    </strong>

                    <small>Awaiting assistance</small>
                </article>

                <article className="hm-stat-card hm-stat-progress">
                    <div className="hm-stat-top">
                        <span>In Progress</span>

                        <LoaderCircle size={21} />
                    </div>

                    <strong>
                        {stats?.inProgress ?? "—"}
                    </strong>

                    <small>Being handled by staff</small>
                </article>

                <article className="hm-stat-card hm-stat-resolved">
                    <div className="hm-stat-top">
                        <span>Resolved</span>

                        <CheckCircle2 size={21} />
                    </div>

                    <strong>
                        {stats?.resolved ?? "—"}
                    </strong>

                    <small>Completed requests</small>
                </article>
            </section>

            {/* Request List */}

            <section className="hm-list-section">
                <div className="hm-list-header">
                    <div>
                        <h2>Customer Requests</h2>

                        <p>
                            {filteredRequests.length}
                            {" "}matching requests
                        </p>
                    </div>

                    <div className="hm-filters">
                        <div className="hm-search">
                            <Search size={18} />

                            <input
                                type="search"
                                aria-label="Search requests"
                                placeholder="Search customers..."
                                value={search}
                                onChange={(event) =>
                                    setSearch(
                                        event.target.value,
                                    )
                                }
                            />
                        </div>

                        {/* Status Filter - Corrected */}

                        <select
                            aria-label="Filter by status"
                            value={statusFilter}
                            disabled={controlsDisabled}
                            onChange={(event) => {
                                setStatusFilter(
                                    event.target.value as StatusFilter,
                                );

                                setSelectedRequest(null);

                                setNotice("");
                            }}
                        >
                            <option value="ALL">
                                All statuses
                            </option>

                            <option value="OPEN">
                                Open
                            </option>

                            <option value="IN_PROGRESS">
                                In progress
                            </option>

                            <option value="RESOLVED">
                                Resolved
                            </option>
                        </select>
                    </div>
                </div>

                {loading ? (
                    <div className="hm-empty-state">
                        <LoaderCircle
                            size={32}
                            className="hm-spinner"
                        />

                        <p>Loading support requests...</p>
                    </div>
                ) : filteredRequests.length === 0 ? (
                    <div className="hm-empty-state">
                        <Headset size={42} />

                        <h3>No requests found</h3>

                        <p>
                            No support requests match
                            the current filters.
                        </p>
                    </div>
                ) : (
                    <div className="hm-table-wrapper">
                        <table className="hm-table">
                            <thead>
                                <tr>
                                    <th>Customer</th>

                                    <th>Reason</th>

                                    <th>Status</th>

                                    <th>Assigned To</th>

                                    <th>Created</th>

                                    <th>Action</th>
                                </tr>
                            </thead>

                            <tbody>
                                {filteredRequests.map(
                                    (request) => (
                                        <tr key={request.id}>
                                            <td>
                                                <div className="hm-customer-cell">
                                                    <div className="hm-customer-avatar">
                                                        <User size={18} />
                                                    </div>

                                                    <div>
                                                        <strong>
                                                            {request.customerName}
                                                        </strong>

                                                        <small>
                                                            {request.customerPhone}
                                                        </small>
                                                    </div>
                                                </div>
                                            </td>

                                            <td>
                                                {formatLabel(
                                                    request.reason,
                                                )}
                                            </td>

                                            <td>
                                                <span
                                                    className={
                                                        `hm-status hm-status-${request.status.toLowerCase()}`
                                                    }
                                                >
                                                    {formatLabel(
                                                        request.status,
                                                    )}
                                                </span>
                                            </td>

                                            <td>
                                                {request.assignedTo ||
                                                    "Unassigned"}
                                            </td>

                                            <td>
                                                {formatDateTime(
                                                    request.createdAt,
                                                )}
                                            </td>

                                            <td>
                                                <button
                                                    type="button"
                                                    className="hm-view-button"
                                                    disabled={
                                                        controlsDisabled
                                                    }
                                                    onClick={() =>
                                                        void openRequest(
                                                            request.id,
                                                        )
                                                    }
                                                >
                                                    View

                                                    <ChevronRight size={16} />
                                                </button>
                                            </td>
                                        </tr>
                                    ),
                                )}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>

            {/* Request Details */}

            {selectedRequest && (
                <section className="hm-details">
                    <div className="hm-details-header">
                        <div>
                            <h2>Support Request Details</h2>

                            <p>
                                Request ID: {selectedRequest.id}
                            </p>
                        </div>

                        <button
                            type="button"
                            className="hm-icon-button"
                            aria-label="Close request details"
                            disabled={controlsDisabled}
                            onClick={closeRequest}
                        >
                            <X size={23} />
                        </button>
                    </div>

                    <div className="hm-details-grid">

                        {/* Customer Information */}

                        <article className="hm-info-card">
                            <h3>
                                <User size={20} />

                                Customer Information
                            </h3>

                            <div className="hm-info-item">
                                <User size={18} />

                                <div>
                                    <span>Customer name</span>

                                    <strong>
                                        {selectedRequest.customerName}
                                    </strong>
                                </div>
                            </div>

                            <div className="hm-info-item">
                                <Phone size={18} />

                                <div>
                                    <span>Phone number</span>

                                    <a
                                        href={`tel:${selectedRequest.customerPhone}`}
                                    >
                                        {selectedRequest.customerPhone}
                                    </a>
                                </div>
                            </div>

                            <div className="hm-info-item">
                                <Mail size={18} />

                                <div>
                                    <span>Email address</span>

                                    {selectedRequest.customerEmail ? (
                                        <a
                                            href={`mailto:${selectedRequest.customerEmail}`}
                                        >
                                            {selectedRequest.customerEmail}
                                        </a>
                                    ) : (
                                        <strong>Not provided</strong>
                                    )}
                                </div>
                            </div>

                            <div className="hm-info-item">
                                <CalendarDays size={18} />

                                <div>
                                    <span>Created at (IST)</span>

                                    <strong>
                                        {formatDateTime(
                                            selectedRequest.createdAt,
                                        )}
                                    </strong>
                                </div>
                            </div>
                        </article>

                        {/* Request Information */}

                        <article className="hm-info-card">
                            <h3>
                                <MessageSquare size={20} />

                                Request Information
                            </h3>

                            <div className="hm-info-item">
                                <div>
                                    <span>Reason</span>

                                    <strong>
                                        {formatLabel(
                                            selectedRequest.reason,
                                        )}
                                    </strong>
                                </div>
                            </div>

                            <div className="hm-info-item">
                                <div>
                                    <span>Current status</span>

                                    <strong>
                                        {formatLabel(
                                            selectedRequest.status,
                                        )}
                                    </strong>
                                </div>
                            </div>

                            <div className="hm-summary">
                                <span>Issue summary</span>

                                <p>
                                    {selectedRequest.summary}
                                </p>
                            </div>

                            <div className="hm-info-item">
                                <div>
                                    <span>Last updated (IST)</span>

                                    <strong>
                                        {formatDateTime(
                                            selectedRequest.updatedAt,
                                        )}
                                    </strong>
                                </div>
                            </div>

                            {selectedRequest.resolvedAt && (
                                <div className="hm-info-item">
                                    <div>
                                        <span>Resolved at (IST)</span>

                                        <strong>
                                            {formatDateTime(
                                                selectedRequest.resolvedAt,
                                            )}
                                        </strong>
                                    </div>
                                </div>
                            )}
                        </article>
                    </div>

                    {/* Update Form */}

                    <form
                        className="hm-update-form"
                        onSubmit={handleSave}
                    >
                        <h3>Manage Request</h3>

                        {resolved && (
                            <div className="hm-notice">
                                <CheckCircle2 size={19} />

                                This request is resolved.
                                Further updates are disabled.
                            </div>
                        )}

                        {requiresRefresh && (
                            <div className="hm-error">
                                <AlertCircle size={19} />

                                <span>
                                    Refresh this request
                                    before attempting another update.
                                </span>
                            </div>
                        )}

                        {/* Request Status - Corrected */}

                        <label className="hm-field">
                            <span>Request status</span>

                            <select
                                value={updatedStatus}
                                disabled={
                                    resolved ||
                                    controlsDisabled ||
                                    requiresRefresh
                                }
                                onChange={(event) =>
                                    setUpdatedStatus(
                                        event.target.value as HandoverStatus,
                                    )
                                }
                            >
                                {getAllowedStatuses(
                                    selectedRequest.status,
                                ).map((status) => (
                                    <option
                                        key={status}
                                        value={status}
                                    >
                                        {formatLabel(status)}
                                    </option>
                                ))}
                            </select>
                        </label>

                        {/* Staff Assignment */}

                        <label className="hm-field">
                            <span>
                                Assigned staff member
                                {updatedStatus === "IN_PROGRESS"
                                    ? " *"
                                    : ""}
                            </span>

                            <input
                                type="text"
                                value={assignedTo}
                                placeholder="Enter staff member name"
                                maxLength={100}
                                required={
                                    updatedStatus === "IN_PROGRESS"
                                }
                                disabled={
                                    resolved ||
                                    controlsDisabled ||
                                    requiresRefresh
                                }
                                onChange={(event) =>
                                    setAssignedTo(
                                        event.target.value,
                                    )
                                }
                            />
                        </label>

                        {/* Internal Staff Notes */}

                        <label className="hm-field">
                            <span>Internal staff notes</span>

                            <textarea
                                value={staffNotes}
                                placeholder="Add follow-up details or resolution notes..."
                                rows={5}
                                maxLength={2000}
                                disabled={
                                    resolved ||
                                    controlsDisabled ||
                                    requiresRefresh
                                }
                                onChange={(event) =>
                                    setStaffNotes(
                                        event.target.value,
                                    )
                                }
                            />

                            <small className="hm-character-count">
                                {staffNotes.length}/2000
                            </small>
                        </label>

                        <p className="hm-privacy-note">
                            Staff notes are internal.
                            Do not include passwords,
                            payment card information or
                            appointment management tokens.
                        </p>

                        {/* Form Actions */}

                        <div className="hm-form-actions">
                            <button
                                type="button"
                                className="hm-secondary-button"
                                disabled={controlsDisabled}
                                onClick={() =>
                                    void openRequest(
                                        selectedRequest.id,
                                    )
                                }
                            >
                                <RefreshCw size={17} />

                                Refresh Request
                            </button>

                            <button
                                type="submit"
                                className="hm-primary-button"
                                disabled={
                                    resolved ||
                                    controlsDisabled ||
                                    requiresRefresh
                                }
                            >
                                {saving ? (
                                    <>
                                        <LoaderCircle
                                            size={18}
                                            className="hm-spinner"
                                        />

                                        Saving...
                                    </>
                                ) : (
                                    <>
                                        <Save size={18} />

                                        Save Changes
                                    </>
                                )}
                            </button>
                        </div>
                    </form>
                </section>
            )}
        </main>
    );
}