import { useEffect, useState } from "react";

import axios from "axios";

import {
    CalendarClock,
    Plus,
    Trash2,
    Save,
} from "lucide-react";

import type { Stylist } from "../../types/stylist";

import type {
    DayOfWeek,
    WorkingDay,
    BreakPeriod,
} from "../../types/schedule";

import {
    getActiveStylists,
} from "../../services/stylistService";

import {
    getSchedule,
    updateSchedule,
} from "../../services/scheduleService";

import "./ServicesPage.css";
import "./SchedulePage.css";

const DAYS: DayOfWeek[] = [
    "MONDAY",
    "TUESDAY",
    "WEDNESDAY",
    "THURSDAY",
    "FRIDAY",
    "SATURDAY",
    "SUNDAY",
];

// Generate an initially unconfigured week
function createEmptySchedule(): WorkingDay[] {

    return DAYS.map((day) => ({
        dayOfWeek: day,
        working: false,
        startTime: null,
        endTime: null,
        breaks: [],
    }));
}

// Generate 15-minute time options
const TIME_OPTIONS = Array.from(
    { length: 96 },
    (_, index) => {

        const hours = Math.floor(index / 4);

        const minutes = (index % 4) * 15;

        return (
            String(hours).padStart(2, "0") +
            ":" +
            String(minutes).padStart(2, "0")
        );
    }
);

function getErrorMessage(error: unknown): string {

    if (axios.isAxiosError(error)) {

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

function SchedulePage() {

    const [stylists, setStylists] =
        useState<Stylist[]>([]);

    const [selectedStylist, setSelectedStylist] =
        useState("");

    const [schedule, setSchedule] =
        useState<WorkingDay[]>(createEmptySchedule);

    const [loading, setLoading] = useState(true);

    const [scheduleLoading, setScheduleLoading] =
        useState(false);

    const [scheduleReady, setScheduleReady] =
        useState(false);

    const [saving, setSaving] = useState(false);

    const [dirty, setDirty] = useState(false);

    const [error, setError] = useState("");

    const [success, setSuccess] = useState("");

    // Load active stylists
    useEffect(() => {

        let cancelled = false;

        async function loadStylists() {

            try {

                const data = await getActiveStylists();

                if (cancelled) return;

                setStylists(data);

                if (data.length > 0) {

                    setScheduleLoading(true);

                    setSelectedStylist(data[0].id);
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

        void loadStylists();

        return () => {
            cancelled = true;
        };

    }, []);

    // Load schedule whenever stylist changes
    useEffect(() => {

        if (!selectedStylist) return;

        let cancelled = false;

        async function loadSchedule() {

            try {

                setScheduleLoading(true);
                setScheduleReady(false);
                setError("");
                setSuccess("");

                const data = await getSchedule(
                    selectedStylist
                );

                if (cancelled) return;

                const completeSchedule = DAYS.map(
                    (day) =>
                        data.find(
                            (item) =>
                                item.dayOfWeek === day
                        ) ?? {
                            dayOfWeek: day,
                            working: false,
                            startTime: null,
                            endTime: null,
                            breaks: [],
                        }
                );

                setSchedule(completeSchedule);
                setDirty(false);
                setScheduleReady(true);

            } catch (error) {

                if (!cancelled) {
                    setError(getErrorMessage(error));
                }

            } finally {

                if (!cancelled) {
                    setScheduleLoading(false);
                }
            }
        }

        void loadSchedule();

        return () => {
            cancelled = true;
        };

    }, [selectedStylist]);

    // Change selected stylist
    function handleStylistChange(id: string) {

        if (
            dirty &&
            !window.confirm(
                "Discard unsaved schedule changes?"
            )
        ) {
            return;
        }

        setScheduleReady(false);
        setScheduleLoading(true);
        setSelectedStylist(id);
    }

    // Update one day
    function updateDay(
        dayOfWeek: DayOfWeek,
        changes: Partial<WorkingDay>
    ) {

        setSchedule((previous) =>
            previous.map((day) =>
                day.dayOfWeek === dayOfWeek
                    ? { ...day, ...changes }
                    : day
            )
        );

        setDirty(true);
        setSuccess("");
    }

    // Toggle working day or weekly off
    function toggleWorking(day: WorkingDay) {

        if (day.working) {

            updateDay(day.dayOfWeek, {
                working: false,
                startTime: null,
                endTime: null,
                breaks: [],
            });

        } else {

            updateDay(day.dayOfWeek, {
                working: true,
                startTime: "10:00",
                endTime: "19:00",
                breaks: [],
            });
        }
    }

    // Add a new break
    function addBreak(day: WorkingDay) {

        updateDay(day.dayOfWeek, {
            breaks: [
                ...day.breaks,
                {
                    startTime: "13:00",
                    endTime: "14:00",
                },
            ],
        });
    }

    // Update an existing break
    function updateBreak(
        day: WorkingDay,
        index: number,
        changes: Partial<BreakPeriod>
    ) {

        updateDay(day.dayOfWeek, {
            breaks: day.breaks.map(
                (period, currentIndex) =>
                    currentIndex === index
                        ? { ...period, ...changes }
                        : period
            ),
        });
    }

    // Remove a break
    function removeBreak(
        day: WorkingDay,
        index: number
    ) {

        updateDay(day.dayOfWeek, {
            breaks: day.breaks.filter(
                (_, currentIndex) =>
                    currentIndex !== index
            ),
        });
    }

    // Apply a standard weekly schedule
    function applyDefaultSchedule() {

        setSchedule(
            DAYS.map((day) => {

                const working = day !== "SUNDAY";

                return {
                    dayOfWeek: day,
                    working,
                    startTime: working ? "10:00" : null,
                    endTime: working ? "19:00" : null,
                    breaks: working
                        ? [
                            {
                                startTime: "13:00",
                                endTime: "14:00",
                            },
                        ]
                        : [],
                };
            })
        );

        setDirty(true);
        setSuccess("");
    }

    // Validate before sending to backend
    function validateSchedule(): string | null {

        for (const day of schedule) {

            if (!day.working) continue;

            if (
                !day.startTime ||
                !day.endTime ||
                day.startTime >= day.endTime
            ) {

                return (
                    `${day.dayOfWeek}: Invalid working hours.`
                );
            }

            const sortedBreaks = [...day.breaks].sort(
                (a, b) =>
                    a.startTime.localeCompare(b.startTime)
            );

            let previousEnd = day.startTime;

            for (const period of sortedBreaks) {

                if (period.startTime >= period.endTime) {

                    return (
                        `${day.dayOfWeek}: Invalid break time.`
                    );
                }

                if (
                    period.startTime < day.startTime ||
                    period.endTime > day.endTime
                ) {

                    return (
                        `${day.dayOfWeek}: Break must be within working hours.`
                    );
                }

                if (period.startTime < previousEnd) {

                    return (
                        `${day.dayOfWeek}: Breaks cannot overlap.`
                    );
                }

                previousEnd = period.endTime;
            }
        }

        return null;
    }

    // Save schedule to backend
    async function handleSave() {

        if (!selectedStylist || !scheduleReady) return;

        setError("");
        setSuccess("");

        const validationError = validateSchedule();

        if (validationError) {

            setError(validationError);
            return;
        }

        try {

            setSaving(true);

            const saved = await updateSchedule(
                selectedStylist,
                {
                    weeklySchedule: schedule,
                }
            );

            setSchedule(saved);
            setDirty(false);

            setSuccess(
                "Weekly schedule saved successfully."
            );

        } catch (error) {

            setError(getErrorMessage(error));

        } finally {

            setSaving(false);
        }
    }

    const workingDays = schedule.filter(
        (day) => day.working
    ).length;

    const selectedName = stylists.find(
        (stylist) => stylist.id === selectedStylist
    )?.name;

    return (

        <div className="services-page schedule-page">

            <div className="services-header">

                <div>

                    <h1>Schedule Management</h1>

                    <p>
                        Configure working hours,
                        weekly offs and breaks.
                    </p>

                </div>

                <CalendarClock size={32} />

            </div>

            {error && (

                <div className="error-message" role="alert">
                    {error}
                </div>

            )}

            {success && (

                <div className="success-message" role="status">
                    {success}
                </div>

            )}

            <div className="service-form-card">

                <div className="form-group">

                    <label htmlFor="schedule-stylist">
                        Select Stylist
                    </label>

                    <select
                        id="schedule-stylist"
                        value={selectedStylist}
                        disabled={
                            loading ||
                            saving ||
                            stylists.length === 0
                        }
                        onChange={(event) =>
                            handleStylistChange(
                                event.target.value
                            )
                        }
                    >

                        <option value="" disabled>
                            Select a stylist
                        </option>

                        {stylists.map((stylist) => (

                            <option
                                key={stylist.id}
                                value={stylist.id}
                            >
                                {stylist.name}
                            </option>

                        ))}

                    </select>

                </div>

            </div>

            {loading || scheduleLoading ? (

                <p>Loading schedule...</p>

            ) : !selectedStylist ? (

                <p>No active stylists found.</p>

            ) : !scheduleReady ? (

                <p>
                    Schedule could not be loaded.
                    Refresh the page and try again.
                </p>

            ) : (

                <>

                    <div className="service-stats">

                        <div className="stat-card">

                            <span>Stylist</span>

                            <h2>{selectedName}</h2>

                        </div>

                        <div className="stat-card">

                            <span>Working Days</span>

                            <h2>{workingDays}</h2>

                        </div>

                        <div className="stat-card">

                            <span>Weekly Offs</span>

                            <h2>{7 - workingDays}</h2>

                        </div>

                    </div>

                    <div className="schedule-toolbar">

                        <h2>Weekly Schedule</h2>

                        <button
                            className="secondary-button"
                            disabled={saving}
                            onClick={applyDefaultSchedule}
                        >
                            Apply Default Schedule
                        </button>

                    </div>

                    <fieldset disabled={saving}>

                        {schedule.map((day) => (

                            <div
                                className="day-card"
                                key={day.dayOfWeek}
                            >

                                <div className="day-header">

                                    <h3>
                                        {day.dayOfWeek}
                                    </h3>

                                    <label className="checkbox-group">

                                        <input
                                            type="checkbox"
                                            checked={day.working}
                                            onChange={() =>
                                                toggleWorking(day)
                                            }
                                        />

                                        Working Day

                                    </label>

                                </div>

                                {day.working ? (

                                    <>

                                        <div className="form-row">

                                            <div className="form-group">

                                                <label>
                                                    Start Time
                                                </label>

                                                <select
                                                    value={day.startTime ?? ""}
                                                    onChange={(event) =>
                                                        updateDay(
                                                            day.dayOfWeek,
                                                            {
                                                                startTime:
                                                                    event.target.value,
                                                            }
                                                        )
                                                    }
                                                >

                                                    {TIME_OPTIONS.map(
                                                        (time) => (
                                                            <option
                                                                key={time}
                                                                value={time}
                                                            >
                                                                {time}
                                                            </option>
                                                        )
                                                    )}

                                                </select>

                                            </div>

                                            <div className="form-group">

                                                <label>
                                                    End Time
                                                </label>

                                                <select
                                                    value={day.endTime ?? ""}
                                                    onChange={(event) =>
                                                        updateDay(
                                                            day.dayOfWeek,
                                                            {
                                                                endTime:
                                                                    event.target.value,
                                                            }
                                                        )
                                                    }
                                                >

                                                    {TIME_OPTIONS.map(
                                                        (time) => (
                                                            <option
                                                                key={time}
                                                                value={time}
                                                            >
                                                                {time}
                                                            </option>
                                                        )
                                                    )}

                                                </select>

                                            </div>

                                        </div>

                                        <div className="break-section">

                                            <h4>Break Periods</h4>

                                            {day.breaks.length === 0 && (

                                                <p>No breaks configured.</p>

                                            )}

                                            {day.breaks.map(
                                                (period, index) => (

                                                    <div
                                                        className="break-row"
                                                        key={index}
                                                    >

                                                        <div className="form-group">

                                                            <label>
                                                                Break Start
                                                            </label>

                                                            <select
                                                                value={period.startTime}
                                                                onChange={(event) =>
                                                                    updateBreak(
                                                                        day,
                                                                        index,
                                                                        {
                                                                            startTime:
                                                                                event.target.value,
                                                                        }
                                                                    )
                                                                }
                                                            >

                                                                {TIME_OPTIONS.map(
                                                                    (time) => (
                                                                        <option
                                                                            key={time}
                                                                            value={time}
                                                                        >
                                                                            {time}
                                                                        </option>
                                                                    )
                                                                )}

                                                            </select>

                                                        </div>

                                                        <div className="form-group">

                                                            <label>
                                                                Break End
                                                            </label>

                                                            <select
                                                                value={period.endTime}
                                                                onChange={(event) =>
                                                                    updateBreak(
                                                                        day,
                                                                        index,
                                                                        {
                                                                            endTime:
                                                                                event.target.value,
                                                                        }
                                                                    )
                                                                }
                                                            >

                                                                {TIME_OPTIONS.map(
                                                                    (time) => (
                                                                        <option
                                                                            key={time}
                                                                            value={time}
                                                                        >
                                                                            {time}
                                                                        </option>
                                                                    )
                                                                )}

                                                            </select>

                                                        </div>

                                                        <button
                                                            type="button"
                                                            className="delete-button"
                                                            aria-label="Remove break"
                                                            onClick={() =>
                                                                removeBreak(
                                                                    day,
                                                                    index
                                                                )
                                                            }
                                                        >
                                                            <Trash2 size={16} />
                                                        </button>

                                                    </div>

                                                )
                                            )}

                                            <button
                                                type="button"
                                                className="secondary-button"
                                                onClick={() => addBreak(day)}
                                            >

                                                <Plus size={16} />

                                                Add Break

                                            </button>

                                        </div>

                                    </>

                                ) : (

                                    <div className="weekly-off">
                                        Weekly off — unavailable
                                        for appointments.
                                    </div>

                                )}

                            </div>

                        ))}

                    </fieldset>

                    <div className="schedule-save-bar">

                        <span>
                            {dirty
                                ? "Unsaved changes"
                                : "No unsaved changes"}
                        </span>

                        <button
                            className="primary-button"
                            disabled={saving || !dirty}
                            onClick={handleSave}
                        >

                            <Save size={18} />

                            {saving
                                ? "Saving..."
                                : "Save Weekly Schedule"}

                        </button>

                    </div>

                </>

            )}

        </div>
    );
}

export default SchedulePage;