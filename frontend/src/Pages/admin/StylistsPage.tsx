import { useEffect, useState } from "react";
import type { ComponentProps } from "react";

import axios from "axios";

import {
    Plus,
    Pencil,
    Trash2,
    RefreshCw,
    Users,
} from "lucide-react";

import type {
    Stylist,
    StylistRequest,
} from "../../types/stylist";

import type {
    SalonService,
} from "../../types/service";

import {
    getStylists,
    createStylist,
    updateStylist,
    deleteStylist,
} from "../../services/stylistService";

import {
    getServices,
} from "../../services/salonService";

import "./ServicesPage.css";
import "./StylistsPage.css";

// Form submission event type
type FormSubmitEvent = Parameters<
    NonNullable<ComponentProps<"form">["onSubmit"]>
>[0];

// Initial form values
const initialForm: StylistRequest = {
    name: "",
    email: "",
    phone: "",
    serviceIds: [],
    active: true,
};

// Handle API errors
function getErrorMessage(error: unknown): string {
    if (axios.isAxiosError(error)) {
        const data = error.response?.data;

        if (typeof data?.message === "string") {
            return data.message;
        }

        if (error.response?.status === 409) {
            return "A stylist with this email already exists.";
        }

        if (error.response?.status === 400) {
            return "Please check the stylist details.";
        }

        if (!error.response) {
            return "Unable to connect to the backend.";
        }
    }

    return "Something went wrong. Please try again.";
}

function StylistsPage() {

    const [stylists, setStylists] =
        useState<Stylist[]>([]);

    const [services, setServices] =
        useState<SalonService[]>([]);

    const [form, setForm] =
        useState<StylistRequest>(initialForm);

    const [editingId, setEditingId] =
        useState<string | null>(null);

    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);

    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");

    // Load stylists and services for refresh and CRUD operations
    async function loadData() {
        try {
            setLoading(true);
            setError("");

            const [stylistData, serviceData] =
                await Promise.all([
                    getStylists(),
                    getServices(),
                ]);

            setStylists(stylistData);
            setServices(serviceData);

        } catch (error) {
            setError(getErrorMessage(error));

        } finally {
            setLoading(false);
        }
    }

    // Load stylists and services when the page opens
    // Corrected useEffect implementation
    useEffect(() => {
        let cancelled = false;

        async function fetchInitialData() {
            try {
                const [stylistData, serviceData] =
                    await Promise.all([
                        getStylists(),
                        getServices(),
                    ]);

                if (!cancelled) {
                    setStylists(stylistData);
                    setServices(serviceData);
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

    // Reset form
    function resetForm() {
        setForm({
            ...initialForm,
            serviceIds: [],
        });

        setEditingId(null);
    }

    // Select or remove a service
    function handleServiceToggle(serviceId: string) {

        setForm((previous) => ({
            ...previous,

            serviceIds: previous.serviceIds.includes(serviceId)

                ? previous.serviceIds.filter(
                    (id) => id !== serviceId
                )

                : [...previous.serviceIds, serviceId],
        }));
    }

    // Convert service ID to service name
    function getServiceName(serviceId: string): string {

        const service = services.find(
            (item) => item.id === serviceId
        );

        return service?.name ?? "Unknown service";
    }

    // Create or update stylist
    async function handleSubmit(
        event: FormSubmitEvent
    ) {
        event.preventDefault();

        setError("");
        setSuccess("");

        // Validate stylist name
        if (!form.name.trim()) {
            setError("Stylist name is required.");
            return;
        }

        // Validate phone number
        if (!/^\d{10}$/.test(form.phone)) {
            setError("Enter a valid 10-digit phone number.");
            return;
        }

        try {
            setSaving(true);

            if (editingId) {

                await updateStylist(editingId, form);

                setSuccess(
                    "Stylist updated successfully."
                );

            } else {

                await createStylist(form);

                setSuccess(
                    "Stylist created successfully."
                );
            }

            resetForm();

            await loadData();

        } catch (error) {
            setError(getErrorMessage(error));

        } finally {
            setSaving(false);
        }
    }

    // Edit stylist
    function handleEdit(stylist: Stylist) {

        setEditingId(stylist.id);

        setForm({
            name: stylist.name,
            email: stylist.email,
            phone: stylist.phone,
            serviceIds: [...stylist.serviceIds],
            active: stylist.active,
        });

        setError("");
        setSuccess("");

        window.scrollTo({
            top: 0,
            behavior: "smooth",
        });
    }

    // Deactivate stylist
    async function handleDelete(stylist: Stylist) {

        const confirmed = window.confirm(
            `Deactivate ${stylist.name}?`
        );

        if (!confirmed) return;

        try {
            setSaving(true);
            setError("");
            setSuccess("");

            await deleteStylist(stylist.id);

            setSuccess(
                "Stylist deactivated successfully."
            );

            if (editingId === stylist.id) {
                resetForm();
            }

            await loadData();

        } catch (error) {
            setError(getErrorMessage(error));

        } finally {
            setSaving(false);
        }
    }

    // Reactivate stylist
    async function handleActivate(stylist: Stylist) {

        try {
            setSaving(true);
            setError("");
            setSuccess("");

            await updateStylist(stylist.id, {
                name: stylist.name,
                email: stylist.email,
                phone: stylist.phone,
                serviceIds: stylist.serviceIds,
                active: true,
            });

            setSuccess(
                "Stylist activated successfully."
            );

            if (editingId === stylist.id) {
                resetForm();
            }

            await loadData();

        } catch (error) {
            setError(getErrorMessage(error));

        } finally {
            setSaving(false);
        }
    }

    // Calculate stylist statistics
    const activeCount = stylists.filter(
        (stylist) => stylist.active
    ).length;

    const inactiveCount =
        stylists.length - activeCount;

    return (
        <div className="services-page stylists-page">

            {/* Page Header */}
            <div className="services-header">

                <div>
                    <h1>Stylist Management</h1>

                    <p>
                        Manage stylists and their assigned services.
                    </p>
                </div>

                <button
                    className="secondary-button"
                    onClick={loadData}
                    disabled={loading || saving}
                >
                    <RefreshCw size={16} />
                    Refresh
                </button>

            </div>

            {/* Stylist Statistics */}
            <div className="service-stats">

                <div className="stat-card">
                    <span>Total Stylists</span>
                    <h2>{stylists.length}</h2>
                </div>

                <div className="stat-card">
                    <span>Active Stylists</span>
                    <h2>{activeCount}</h2>
                </div>

                <div className="stat-card">
                    <span>Inactive Stylists</span>
                    <h2>{inactiveCount}</h2>
                </div>

            </div>

            {/* Error Message */}
            {error && (
                <div className="error-message" role="alert">
                    {error}
                </div>
            )}

            {/* Success Message */}
            {success && (
                <div className="success-message" role="status">
                    {success}
                </div>
            )}

            {/* Stylist Form */}
            <div className="service-form-card">

                <h2>
                    {editingId
                        ? "Edit Stylist"
                        : "Add New Stylist"}
                </h2>

                <form onSubmit={handleSubmit}>

                    <fieldset disabled={saving || loading}>

                        {/* Stylist Name */}
                        <div className="form-group">

                            <label htmlFor="stylist-name">
                                Full Name
                            </label>

                            <input
                                id="stylist-name"
                                type="text"
                                placeholder="e.g. Priya Sharma"
                                required
                                maxLength={100}
                                value={form.name}
                                onChange={(event) =>
                                    setForm({
                                        ...form,
                                        name: event.target.value,
                                    })
                                }
                            />

                        </div>

                        <div className="form-row">

                            {/* Email */}
                            <div className="form-group">

                                <label htmlFor="stylist-email">
                                    Email
                                </label>

                                <input
                                    id="stylist-email"
                                    type="email"
                                    placeholder="stylist@example.com"
                                    required
                                    maxLength={254}
                                    value={form.email}
                                    onChange={(event) =>
                                        setForm({
                                            ...form,
                                            email: event.target.value,
                                        })
                                    }
                                />

                            </div>

                            {/* Phone Number */}
                            <div className="form-group">

                                <label htmlFor="stylist-phone">
                                    Phone Number
                                </label>

                                <input
                                    id="stylist-phone"
                                    type="tel"
                                    inputMode="numeric"
                                    placeholder="10-digit phone number"
                                    pattern="[0-9]{10}"
                                    maxLength={10}
                                    required
                                    value={form.phone}
                                    onChange={(event) =>
                                        setForm({
                                            ...form,
                                            phone: event.target.value,
                                        })
                                    }
                                />

                            </div>

                        </div>

                        {/* Assign Services */}
                        <div className="form-group">

                            <label>Assign Services</label>

                            <p className="assignment-description">
                                Select the services this stylist
                                is qualified to perform.
                            </p>

                            {services.length === 0 ? (

                                <p>No salon services found.</p>

                            ) : (

                                <div className="service-selection-grid">

                                    {services.map((service) => {

                                        const isSelected =
                                            form.serviceIds.includes(
                                                service.id
                                            );

                                        return (
                                            <label
                                                key={service.id}
                                                className={
                                                    isSelected
                                                        ? "service-option selected"
                                                        : "service-option"
                                                }
                                            >

                                                <input
                                                    type="checkbox"
                                                    checked={isSelected}
                                                    disabled={
                                                        !service.active &&
                                                        !isSelected
                                                    }
                                                    onChange={() =>
                                                        handleServiceToggle(
                                                            service.id
                                                        )
                                                    }
                                                />

                                                <div>

                                                    <strong>
                                                        {service.name}
                                                    </strong>

                                                    <span>
                                                        {service.durationMinutes} min
                                                        {" · ₹"}
                                                        {service.price.toLocaleString(
                                                            "en-IN"
                                                        )}
                                                    </span>

                                                    {!service.active && (
                                                        <small>
                                                            Inactive service
                                                        </small>
                                                    )}

                                                </div>

                                            </label>
                                        );
                                    })}

                                </div>
                            )}

                            <p className="selection-count">
                                {form.serviceIds.length}
                                {" services selected"}
                            </p>

                        </div>

                        {/* Active Status */}
                        <label className="checkbox-group">

                            <input
                                type="checkbox"
                                checked={form.active}
                                onChange={(event) =>
                                    setForm({
                                        ...form,
                                        active: event.target.checked,
                                    })
                                }
                            />

                            Active stylist

                        </label>

                        {/* Form Actions */}
                        <div className="form-actions">

                            <button
                                type="submit"
                                className="primary-button"
                                disabled={saving || loading}
                            >

                                <Plus size={18} />

                                {saving
                                    ? "Saving..."
                                    : editingId
                                        ? "Update Stylist"
                                        : "Add Stylist"}

                            </button>

                            {editingId && (

                                <button
                                    type="button"
                                    className="secondary-button"
                                    onClick={resetForm}
                                >
                                    Cancel
                                </button>

                            )}

                        </div>

                    </fieldset>

                </form>

            </div>

            {/* Existing Stylists */}
            <div className="service-list-card">

                <h2>Existing Stylists</h2>

                {loading ? (

                    <p>Loading stylists...</p>

                ) : stylists.length === 0 ? (

                    <div className="empty-state">

                        <Users size={32} />

                        <p>No stylists found.</p>

                        <span>Add your first stylist.</span>

                    </div>

                ) : (

                    <div className="stylist-grid">

                        {stylists.map((stylist) => (

                            <div
                                className="stylist-card"
                                key={stylist.id}
                            >

                                {/* Stylist Header */}
                                <div className="stylist-card-header">

                                    <div className="stylist-avatar">
                                        {stylist.name.charAt(0).toUpperCase()}
                                    </div>

                                    <div className="stylist-identity">

                                        <h3>{stylist.name}</h3>

                                        <span
                                            className={
                                                stylist.active
                                                    ? "status-active"
                                                    : "status-inactive"
                                            }
                                        >
                                            {stylist.active
                                                ? "Active"
                                                : "Inactive"}
                                        </span>

                                    </div>

                                </div>

                                {/* Contact Details */}
                                <div className="stylist-contact">

                                    <p>{stylist.email}</p>
                                    <p>{stylist.phone}</p>

                                </div>

                                {/* Assigned Services */}
                                <div className="assigned-services">

                                    <strong>Assigned Services</strong>

                                    <div className="service-tags">

                                        {stylist.serviceIds.length === 0 ? (

                                            <span>No services assigned</span>

                                        ) : (

                                            stylist.serviceIds.map((id) => (

                                                <span
                                                    className="service-tag"
                                                    key={id}
                                                >
                                                    {getServiceName(id)}
                                                </span>

                                            ))

                                        )}

                                    </div>

                                </div>

                                {/* Stylist Actions */}
                                <div className="table-actions">

                                    <button
                                        className="edit-button"
                                        disabled={saving}
                                        onClick={() =>
                                            handleEdit(stylist)
                                        }
                                    >
                                        <Pencil size={15} />
                                        Edit
                                    </button>

                                    {stylist.active ? (

                                        <button
                                            className="delete-button"
                                            disabled={saving}
                                            onClick={() =>
                                                handleDelete(stylist)
                                            }
                                        >
                                            <Trash2 size={15} />
                                            Deactivate
                                        </button>

                                    ) : (

                                        <button
                                            className="activate-button"
                                            disabled={saving}
                                            onClick={() =>
                                                handleActivate(stylist)
                                            }
                                        >
                                            Activate
                                        </button>

                                    )}

                                </div>

                            </div>

                        ))}

                    </div>

                )}

            </div>

        </div>
    );
}

export default StylistsPage;