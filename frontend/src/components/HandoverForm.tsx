import { useRef, useState } from "react";

import type { SubmitEvent } from "react";

import {
    Headset,
    User,
    Phone,
    Mail,
    MessageSquare,
    ShieldCheck,
    AlertCircle,
    CheckCircle,
    LoaderCircle,
    X,
} from "lucide-react";

import axios from "axios";

import type {
    HandoverSuggestion,
    CustomerHandoverResponse,
} from "../types/handover";

import {
    createHandover,
} from "../services/handoverService";

import "./HandoverForm.css";

interface HandoverFormProps {
    sessionId: string;

    suggestion: HandoverSuggestion;

    onCancel: () => void;

    onSuccess: (
        response: CustomerHandoverResponse,
    ) => void;
}

// Convert backend enum into readable text.

function formatReason(reason: string): string {

    return reason
        .toLowerCase()
        .replaceAll("_", " ")
        .replace(/^./, (character) =>
            character.toUpperCase(),
        );
}

// Extract useful API error messages.

function getErrorMessage(error: unknown): string {

    if (axios.isAxiosError(error)) {

        const status = error.response?.status;

        if (status === 404 || status === 410) {

            return (
                "Your chat session is invalid or expired. " +
                "Please start a new conversation."
            );
        }

        if (status === 409) {

            return (
                "A conflicting request was detected. " +
                "Please try again."
            );
        }

        if (error.code === "ECONNABORTED") {

            return (
                "The request timed out. You can retry. " +
                "An existing active request will not be duplicated."
            );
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

        if (status === 400) {

            return "Please check the information you entered.";
        }
    }

    return (
        "Unable to submit your support request. " +
        "Please try again."
    );
}

export default function HandoverForm({

    sessionId,

    suggestion,

    onCancel,

    onSuccess,

}: HandoverFormProps) {

    const [customerName, setCustomerName] =
        useState("");

    const [customerPhone, setCustomerPhone] =
        useState("");

    const [customerEmail, setCustomerEmail] =
        useState("");

    const [summary, setSummary] =
        useState(suggestion.summary);

    const [consent, setConsent] =
        useState(false);

    const [submitting, setSubmitting] =
        useState(false);

    const [error, setError] =
        useState("");

    const [result, setResult] =
        useState<CustomerHandoverResponse | null>(
            null,
        );

    const submittingRef = useRef(false);

    // Submit customer support request.

    async function handleSubmit(
        event: SubmitEvent<HTMLFormElement>,
    ) {

        event.preventDefault();

        if (submittingRef.current || result) {

            return;
        }

        setError("");

        const name = customerName.trim();

        const phone = customerPhone
            .trim()
            .replace(/[\s()-]/g, "");

        const email = customerEmail.trim();

        const issueSummary = summary.trim();

        // Validate the chat session.

        if (!sessionId) {

            setError(
                "A valid chat session is required.",
            );

            return;
        }

        // Validate customer name.

        if (!name || name.length > 100) {

            setError(
                "Please enter a valid name.",
            );

            return;
        }

        // Validate phone number.

        if (!/^\+?[0-9]{10,15}$/.test(phone)) {

            setError(
                "Please enter a valid phone number.",
            );

            return;
        }

        // Validate issue summary.

        if (
            issueSummary.length < 5 ||
            issueSummary.length > 1000
        ) {

            setError(
                "Your issue summary must contain 5 to 1000 characters.",
            );

            return;
        }

        // Require explicit customer consent.

        if (!consent) {

            setError(
                "Please agree to be contacted by the salon team.",
            );

            return;
        }

        submittingRef.current = true;

        setSubmitting(true);

        let response: CustomerHandoverResponse;

        try {

            response = await createHandover({

                sessionId,

                customerName: name,

                customerPhone: phone,

                customerEmail: email || undefined,

                reason: suggestion.reason,

                summary: issueSummary,

                consent: true,
            });

        } catch (requestError) {

            setError(
                getErrorMessage(requestError),
            );

            return;

        } finally {

            submittingRef.current = false;

            setSubmitting(false);
        }

        setResult(response);

        // Clear personal details after submission.

        setCustomerName("");

        setCustomerPhone("");

        setCustomerEmail("");

        setConsent(false);

        // Notify the parent chatbot component.

        onSuccess(response);
    }

    // Successful submission interface.

    if (result) {

        return (

            <section
                className="handover-form-card"
                aria-label="Support request submitted"
            >

                <div className="handover-success">

                    <CheckCircle size={38} />

                    <h3>
                        {result.alreadyExists
                            ? "Existing Support Request"
                            : "Support Request Submitted"}
                    </h3>

                    <p>{result.message}</p>

                    <div className="handover-request-details">

                        <span>Request ID</span>

                        <strong>
                            {result.requestId}
                        </strong>

                        <span>Status</span>

                        <strong>
                            {formatReason(result.status)}
                        </strong>

                    </div>

                    <button
                        type="button"
                        className="handover-submit-button"
                        onClick={onCancel}
                    >
                        Done
                    </button>

                </div>

            </section>
        );
    }

    // Customer handover form.

    return (

        <section
            className="handover-form-card"
            aria-label="Request human assistance"
        >

            <div className="handover-header">

                <div className="handover-header-icon">

                    <Headset size={24} />

                </div>

                <div className="handover-heading">

                    <h3>Request Human Assistance</h3>

                    <p>
                        Get assistance from our salon team.
                    </p>

                </div>

                <button
                    type="button"
                    className="handover-close-button"
                    aria-label="Close handover form"
                    onClick={onCancel}
                    disabled={submitting}
                >

                    <X size={20} />

                </button>

            </div>

            {error && (

                <div
                    className="handover-error"
                    role="alert"
                >

                    <AlertCircle size={18} />

                    <span>{error}</span>

                </div>
            )}

            <form
                className="handover-form"
                onSubmit={handleSubmit}
            >

                <label className="handover-field">

                    <span>

                        <User size={15} />

                        Full name *

                    </span>

                    <input
                        type="text"
                        value={customerName}
                        onChange={(event) =>
                            setCustomerName(
                                event.target.value,
                            )
                        }
                        placeholder="Enter your full name"
                        autoComplete="name"
                        maxLength={100}
                        disabled={submitting}
                        required
                    />

                </label>

                <label className="handover-field">

                    <span>

                        <Phone size={15} />

                        Phone number *

                    </span>

                    <input
                        type="tel"
                        value={customerPhone}
                        onChange={(event) =>
                            setCustomerPhone(
                                event.target.value,
                            )
                        }
                        placeholder="Enter your phone number"
                        autoComplete="tel"
                        maxLength={25}
                        disabled={submitting}
                        required
                    />

                </label>

                <label className="handover-field">

                    <span>

                        <Mail size={15} />

                        Email (optional)

                    </span>

                    <input
                        type="email"
                        value={customerEmail}
                        onChange={(event) =>
                            setCustomerEmail(
                                event.target.value,
                            )
                        }
                        placeholder="Enter your email"
                        autoComplete="email"
                        maxLength={254}
                        disabled={submitting}
                    />

                </label>

                <label className="handover-field">

                    <span>Reason for assistance</span>

                    <input
                        type="text"
                        value={formatReason(
                            suggestion.reason,
                        )}
                        readOnly
                    />

                </label>

                <label className="handover-field">

                    <span>

                        <MessageSquare size={15} />

                        Issue summary *

                    </span>

                    <textarea
                        value={summary}
                        onChange={(event) =>
                            setSummary(
                                event.target.value,
                            )
                        }
                        rows={4}
                        minLength={5}
                        maxLength={1000}
                        disabled={submitting}
                        required
                    />

                    <small className="handover-character-count">

                        {summary.length}/1000

                    </small>

                </label>

                <div className="handover-privacy-note">

                    <ShieldCheck size={19} />

                    <p>
                        Your contact details will be submitted
                        directly to the salon support system.
                        Please do not include passwords,
                        payment card details or booking
                        management tokens.
                    </p>

                </div>

                <label className="handover-consent">

                    <input
                        type="checkbox"
                        checked={consent}
                        onChange={(event) =>
                            setConsent(
                                event.target.checked,
                            )
                        }
                        disabled={submitting}
                        required
                    />

                    <span>
                        I agree to be contacted by the
                        salon team regarding this request.
                    </span>

                </label>

                <div className="handover-actions">

                    <button
                        type="button"
                        className="handover-cancel-button"
                        onClick={onCancel}
                        disabled={submitting}
                    >
                        Cancel
                    </button>

                    <button
                        type="submit"
                        className="handover-submit-button"
                        disabled={
                            submitting || !consent
                        }
                    >

                        {submitting ? (

                            <>

                                <LoaderCircle
                                    size={18}
                                    className="handover-spinner"
                                />

                                Submitting...

                            </>

                        ) : (

                            <>

                                <Headset size={18} />

                                Submit Request

                            </>
                        )}

                    </button>

                </div>

            </form>

        </section>
    );
}