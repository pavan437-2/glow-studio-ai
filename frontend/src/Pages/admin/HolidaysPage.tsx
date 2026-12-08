import { useEffect, useState } from "react";
import type { ComponentProps } from "react";

import axios from "axios";

import {
    CalendarDays,
    Plus,
    Trash2,
} from "lucide-react";

import type {
    Holiday,
    HolidayRequest,
} from "../../types/holiday";

import type { Stylist } from "../../types/stylist";

import {
    getHolidays,
    createHoliday,
    deleteHoliday,
} from "../../services/holidayService";

import {
    getStylists,
} from "../../services/stylistService";

import "./ServicesPage.css";
import "./SchedulePage.css";

// Form submission event type
type FormSubmitEvent = Parameters<
    NonNullable<ComponentProps<"form">["onSubmit"]>
>[0];

// Initial form values
const initialForm: HolidayRequest = {
    date: "",
    reason: "",
    stylistId: null,
};

// Handle API errors
function getErrorMessage(error: unknown): string {

    if (axios.isAxiosError(error)) {

        if (error.response?.status === 409) {
            return "A holiday already exists for this date and stylist.";
        }

        const data = error.response?.data;

        if (typeof data?.message === "string") {
            return data.message;
        }

        if (typeof data?.detail === "string") {
            return data.detail;
        }

        if (!error.response) {
            return "Unable to connect to the backend.";
        }
    }

    return "Unable to complete the request.";
}

function HolidaysPage() {

    const [holidays, setHolidays] =
        useState<Holiday[]>([]);

    const [stylists, setStylists] =
        useState<Stylist[]>([]);

    const [form, setForm] =
        useState<HolidayRequest>(initialForm);

    const [loading, setLoading] = useState(true);

    const [saving, setSaving] = useState(false);

    const [error, setError] = useState("");

    const [success, setSuccess] = useState("");

    // Refresh holidays and stylists after CRUD operations
    async function loadData() {

        try {

            setLoading(true);
            setError("");

            const [holidayData, stylistData] =
                await Promise.all([
                    getHolidays(),
                    getStylists(),
                ]);

            setHolidays(holidayData);
            setStylists(stylistData);

        } catch (error) {

            setError(getErrorMessage(error));

        } finally {

            setLoading(false);
        }
    }

    // Initial data loading
    // Fixed react-hooks/set-state-in-effect error
    useEffect(() => {

        let cancelled = false;

        async function fetchInitialData() {

            try {

                const [holidayData, stylistData] =
                    await Promise.all([
                        getHolidays(),
                        getStylists(),
                    ]);

                if (!cancelled) {

                    setHolidays(holidayData);
                    setStylists(stylistData);
                }

            } catch (error) {

                if (!cancelled) {

                    setError(getErrorMessage(error));
                }

            } finally {

                if (!cancelled) {

                    setLoading(false);
                }
            }
        }

        void fetchInitialData();

        return () => {
            cancelled = true;
        };

    }, []);

    // Convert stylist ID into display name
    function getStylistName(
        stylistId: string | null
    ): string {

        if (stylistId === null) {
            return "Entire Salon";
        }

        return stylists.find(
            (stylist) => stylist.id === stylistId
        )?.name ?? "Unknown Stylist";
    }

    // Create holiday
    async function handleSubmit(
        event: FormSubmitEvent
    ) {

        event.preventDefault();

        setError("");
        setSuccess("");

        // Validate form
        if (!form.date || !form.reason.trim()) {

            setError("Date and reason are required.");
            return;
        }

        try {

            setSaving(true);

            await createHoliday({
                ...form,
                reason: form.reason.trim(),
            });

            setSuccess(
                "Holiday created successfully."
            );

            // Reset form after successful creation
            setForm({ ...initialForm });

            // Refresh holiday list
            await loadData();

        } catch (error) {

            setError(getErrorMessage(error));

        } finally {

            setSaving(false);
        }
    }

    // Delete holiday
    async function handleDelete(holiday: Holiday) {

        const confirmed = window.confirm(
            `Remove holiday: ${holiday.reason}?`
        );

        if (!confirmed) return;

        try {

            setSaving(true);
            setError("");
            setSuccess("");

            await deleteHoliday(holiday.id);

            setSuccess(
                "Holiday removed successfully."
            );

            // Refresh holiday list
            await loadData();

        } catch (error) {

            setError(getErrorMessage(error));

        } finally {

            setSaving(false);
        }
    }

    // Calculate salon-wide holidays
    const salonHolidays = holidays.filter(
        (holiday) => holiday.stylistId === null
    ).length;

    return (

        <div className="services-page holidays-page">

            {/* Page Header */}
            <div className="services-header">

                <div>

                    <h1>Holiday Management</h1>

                    <p>
                        Manage salon closures and
                        individual stylist holidays.
                    </p>

                </div>

                <CalendarDays size={32} />

            </div>

            {/* Holiday Statistics */}
            <div className="service-stats">

                <div className="stat-card">

                    <span>Total Holidays</span>

                    <h2>{holidays.length}</h2>

                </div>

                <div className="stat-card">

                    <span>Salon Holidays</span>

                    <h2>{salonHolidays}</h2>

                </div>

                <div className="stat-card">

                    <span>Stylist Holidays</span>

                    <h2>
                        {holidays.length - salonHolidays}
                    </h2>

                </div>

            </div>

            {/* Error Message */}
            {error && (

                <div
                    className="error-message"
                    role="alert"
                >
                    {error}
                </div>

            )}

            {/* Success Message */}
            {success && (

                <div
                    className="success-message"
                    role="status"
                >
                    {success}
                </div>

            )}

            {/* Add Holiday Form */}
            <div className="service-form-card">

                <h2>Add Holiday</h2>

                <form onSubmit={handleSubmit}>

                    {/* Holiday Date */}
                    <div className="form-group">

                        <label htmlFor="holiday-date">
                            Holiday Date
                        </label>

                        <input
                            id="holiday-date"
                            type="date"
                            required
                            value={form.date}
                            onChange={(event) =>
                                setForm({
                                    ...form,
                                    date: event.target.value,
                                })
                            }
                        />

                    </div>

                    {/* Holiday Reason */}
                    <div className="form-group">

                        <label htmlFor="holiday-reason">
                            Reason
                        </label>

                        <input
                            id="holiday-reason"
                            type="text"
                            placeholder="e.g. Christmas"
                            required
                            maxLength={200}
                            value={form.reason}
                            onChange={(event) =>
                                setForm({
                                    ...form,
                                    reason: event.target.value,
                                })
                            }
                        />

                    </div>

                    {/* Holiday Scope */}
                    <div className="form-group">

                        <label htmlFor="holiday-scope">
                            Applies To
                        </label>

                        <select
                            id="holiday-scope"
                            value={form.stylistId ?? ""}
                            onChange={(event) =>
                                setForm({
                                    ...form,
                                    stylistId:
                                        event.target.value || null,
                                })
                            }
                        >

                            <option value="">
                                Entire Salon
                            </option>

                            {stylists
                                .filter(
                                    (stylist) => stylist.active
                                )
                                .map((stylist) => (

                                    <option
                                        key={stylist.id}
                                        value={stylist.id}
                                    >
                                        {stylist.name}
                                    </option>

                                ))}

                        </select>

                    </div>

                    {/* Submit Button */}
                    <button
                        type="submit"
                        className="primary-button"
                        disabled={saving || loading}
                    >

                        <Plus size={18} />

                        {saving ? "Saving..." : "Add Holiday"}

                    </button>

                </form>

            </div>

            {/* Existing Holidays */}
            <div className="service-list-card">

                <h2>Configured Holidays</h2>

                {loading ? (

                    <p>Loading holidays...</p>

                ) : holidays.length === 0 ? (

                    <p>No holidays configured.</p>

                ) : (

                    <div className="holiday-list">

                        {holidays.map((holiday) => (

                            <div
                                className="holiday-card"
                                key={holiday.id}
                            >

                                <div>

                                    {/* Holiday Reason */}
                                    <h3>{holiday.reason}</h3>

                                    {/* Holiday Date */}
                                    <p>
                                        {new Date(
                                            holiday.date +
                                            "T00:00:00+05:30"
                                        ).toLocaleDateString(
                                            "en-IN",
                                            {
                                                day: "numeric",
                                                month: "long",
                                                year: "numeric",
                                                timeZone: "Asia/Kolkata",
                                            }
                                        )}
                                    </p>

                                    {/* Holiday Scope */}
                                    <span className="holiday-scope">

                                        {getStylistName(
                                            holiday.stylistId
                                        )}

                                    </span>

                                </div>

                                {/* Remove Holiday */}
                                <button
                                    className="delete-button"
                                    disabled={saving}
                                    onClick={() =>
                                        handleDelete(holiday)
                                    }
                                >

                                    <Trash2 size={16} />

                                    Remove

                                </button>

                            </div>

                        ))}

                    </div>

                )}

            </div>

        </div>
    );
}

export default HolidaysPage;