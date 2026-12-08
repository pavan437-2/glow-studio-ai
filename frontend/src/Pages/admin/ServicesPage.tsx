import { useEffect, useState } from "react";
import type { SubmitEvent } from "react";
import axios from "axios";

import {
    Plus,
    Pencil,
    Trash2,
    RefreshCw,
    Scissors,
} from "lucide-react";

import type {
    SalonService,
    ServiceRequest,
} from "../../types/service";

import {
    getServices,
    createService,
    updateService,
    deleteService,
} from "../../services/salonService";

import "./ServicesPage.css";

const initialForm: ServiceRequest = {
    name: "",
    description: "",
    durationMinutes: 30,
    price: 0,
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
            return "A service with this name already exists.";
        }

        if (error.response?.status === 400) {
            return "Please check the service details.";
        }

        if (!error.response) {
            return "Unable to connect to the backend.";
        }
    }

    return "Something went wrong. Please try again.";
}

function ServicesPage() {
    const [services, setServices] =
        useState<SalonService[]>([]);

    const [form, setForm] =
        useState<ServiceRequest>(initialForm);

    const [editingId, setEditingId] =
        useState<string | null>(null);

    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);

    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");

    // Fetch services for refresh and CRUD operations
    async function loadServices() {
        try {
            setLoading(true);
            setError("");

            const data = await getServices();

            setServices(data);
        } catch (error) {
            setError(getErrorMessage(error));
        } finally {
            setLoading(false);
        }
    }

    // Load services when the page opens
    useEffect(() => {
        let cancelled = false;

        async function fetchInitialServices() {
            try {
                const data = await getServices();

                if (!cancelled) {
                    setServices(data);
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

        void fetchInitialServices();

        return () => {
            cancelled = true;
        };
    }, []);

    // Reset the form
    function resetForm() {
        setForm({ ...initialForm });
        setEditingId(null);
    }

    // Create or update service
    async function handleSubmit(
        event: SubmitEvent<HTMLFormElement>
    ) {
        event.preventDefault();

        setError("");
        setSuccess("");

        // Validate service name
        if (!form.name.trim()) {
            setError("Service name is required.");
            return;
        }

        // Validate service duration
        if (
            form.durationMinutes < 15 ||
            form.durationMinutes > 480 ||
            form.durationMinutes % 15 !== 0
        ) {
            setError(
                "Duration must be between 15 and 480 minutes, in multiples of 15."
            );
            return;
        }

        // Validate price
        if (form.price <= 0) {
            setError("Price must be greater than zero.");
            return;
        }

        try {
            setSaving(true);

            if (editingId) {
                await updateService(editingId, form);

                setSuccess("Service updated successfully.");
            } else {
                await createService(form);

                setSuccess("Service created successfully.");
            }

            resetForm();

            await loadServices();

        } catch (error) {
            setError(getErrorMessage(error));
        } finally {
            setSaving(false);
        }
    }

    // Populate the form for editing
    function handleEdit(service: SalonService) {
        setEditingId(service.id);

        setForm({
            name: service.name,
            description: service.description ?? "",
            durationMinutes: service.durationMinutes,
            price: service.price,
            active: service.active,
        });

        setError("");
        setSuccess("");

        window.scrollTo({
            top: 0,
            behavior: "smooth",
        });
    }

    // Deactivate service
    async function handleDelete(service: SalonService) {
        const confirmed = window.confirm(
            `Deactivate ${service.name}?`
        );

        if (!confirmed) return;

        try {
            setSaving(true);
            setError("");
            setSuccess("");

            await deleteService(service.id);

            setSuccess("Service deactivated successfully.");

            if (editingId === service.id) {
                resetForm();
            }

            await loadServices();

        } catch (error) {
            setError(getErrorMessage(error));
        } finally {
            setSaving(false);
        }
    }

    // Reactivate service
    async function handleActivate(service: SalonService) {
        try {
            setSaving(true);
            setError("");
            setSuccess("");

            await updateService(service.id, {
                name: service.name,
                description: service.description ?? "",
                durationMinutes: service.durationMinutes,
                price: service.price,
                active: true,
            });

            setSuccess("Service activated successfully.");

            if (editingId === service.id) {
                resetForm();
            }

            await loadServices();

        } catch (error) {
            setError(getErrorMessage(error));
        } finally {
            setSaving(false);
        }
    }

    // Calculate service statistics
    const activeCount = services.filter(
        (service) => service.active
    ).length;

    const inactiveCount = services.length - activeCount;

    return (
        <div className="services-page">

            {/* Page Header */}
            <div className="services-header">
                <div>
                    <h1>Service Management</h1>

                    <p>
                        Manage services offered by Glow Studio.
                    </p>
                </div>

                <button
                    className="secondary-button"
                    onClick={loadServices}
                    disabled={loading || saving}
                >
                    <RefreshCw size={16} />
                    Refresh
                </button>
            </div>

            {/* Service Statistics */}
            <div className="service-stats">
                <div className="stat-card">
                    <span>Total Services</span>
                    <h2>{services.length}</h2>
                </div>

                <div className="stat-card">
                    <span>Active Services</span>
                    <h2>{activeCount}</h2>
                </div>

                <div className="stat-card">
                    <span>Inactive Services</span>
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

            {/* Service Form */}
            <div className="service-form-card">

                <h2>
                    {editingId
                        ? "Edit Service"
                        : "Add New Service"}
                </h2>

                <form onSubmit={handleSubmit}>

                    {/* Service Name */}
                    <div className="form-group">
                        <label htmlFor="service-name">
                            Service Name
                        </label>

                        <input
                            id="service-name"
                            type="text"
                            placeholder="e.g. Haircut"
                            value={form.name}
                            maxLength={100}
                            required
                            onChange={(event) =>
                                setForm({
                                    ...form,
                                    name: event.target.value,
                                })
                            }
                        />
                    </div>

                    {/* Description */}
                    <div className="form-group">
                        <label htmlFor="description">
                            Description
                        </label>

                        <textarea
                            id="description"
                            placeholder="Describe the service"
                            value={form.description}
                            maxLength={500}
                            onChange={(event) =>
                                setForm({
                                    ...form,
                                    description: event.target.value,
                                })
                            }
                        />
                    </div>

                    <div className="form-row">

                        {/* Duration */}
                        <div className="form-group">
                            <label htmlFor="duration">
                                Duration (minutes)
                            </label>

                            <input
                                id="duration"
                                type="number"
                                min={15}
                                max={480}
                                step={15}
                                required
                                value={form.durationMinutes}
                                onChange={(event) =>
                                    setForm({
                                        ...form,
                                        durationMinutes:
                                            Number(event.target.value),
                                    })
                                }
                            />
                        </div>

                        {/* Price */}
                        <div className="form-group">
                            <label htmlFor="price">
                                Price (₹)
                            </label>

                            <input
                                id="price"
                                type="number"
                                min={0.01}
                                max={99999999.99}
                                step={0.01}
                                required
                                value={form.price}
                                onChange={(event) =>
                                    setForm({
                                        ...form,
                                        price:
                                            Number(event.target.value),
                                    })
                                }
                            />
                        </div>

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

                        Active service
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
                                    ? "Update Service"
                                    : "Add Service"}
                        </button>

                        {editingId && (
                            <button
                                type="button"
                                className="secondary-button"
                                disabled={saving}
                                onClick={resetForm}
                            >
                                Cancel
                            </button>
                        )}

                    </div>

                </form>
            </div>

            {/* Existing Services */}
            <div className="service-list-card">

                <h2>Existing Services</h2>

                {loading ? (
                    <p>Loading services...</p>
                ) : services.length === 0 ? (
                    <div className="empty-state">
                        <Scissors size={32} />

                        <p>No services found.</p>

                        <span>
                            Add your first salon service.
                        </span>
                    </div>
                ) : (
                    <div className="table-wrapper">

                        <table className="services-table">

                            <thead>
                                <tr>
                                    <th>Name</th>
                                    <th>Duration</th>
                                    <th>Price</th>
                                    <th>Status</th>
                                    <th>Actions</th>
                                </tr>
                            </thead>

                            <tbody>
                                {services.map((service) => (
                                    <tr key={service.id}>

                                        <td>
                                            <strong>
                                                {service.name}
                                            </strong>

                                            <p>
                                                {service.description}
                                            </p>
                                        </td>

                                        <td>
                                            {service.durationMinutes} min
                                        </td>

                                        <td>
                                            ₹{service.price.toLocaleString(
                                                "en-IN"
                                            )}
                                        </td>

                                        <td>
                                            <span
                                                className={
                                                    service.active
                                                        ? "status-active"
                                                        : "status-inactive"
                                                }
                                            >
                                                {service.active
                                                    ? "Active"
                                                    : "Inactive"}
                                            </span>
                                        </td>

                                        <td>
                                            <div className="table-actions">

                                                <button
                                                    className="edit-button"
                                                    disabled={saving}
                                                    onClick={() =>
                                                        handleEdit(service)
                                                    }
                                                >
                                                    <Pencil size={15} />
                                                    Edit
                                                </button>

                                                {service.active ? (
                                                    <button
                                                        className="delete-button"
                                                        disabled={saving}
                                                        onClick={() =>
                                                            handleDelete(service)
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
                                                            handleActivate(service)
                                                        }
                                                    >
                                                        Activate
                                                    </button>
                                                )}

                                            </div>
                                        </td>

                                    </tr>
                                ))}
                            </tbody>

                        </table>

                    </div>
                )}

            </div>

        </div>
    );
}

export default ServicesPage;