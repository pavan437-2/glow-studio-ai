import {
    useRef,
    useState,
} from "react";

import type {
    SubmitEvent,
} from "react";

import {
    Link,
    Navigate,
    useLocation,
    useNavigate,
} from "react-router-dom";

import axios from "axios";

import {
    ShieldCheck,
    Mail,
    LockKeyhole,
    Eye,
    EyeOff,
    ArrowLeft,
    LoaderCircle,
    AlertCircle,
} from "lucide-react";

import { useAuth } from "../hooks/useAuth";

import "./AdminLoginPage.css";

export default function AdminLoginPage() {

    const navigate = useNavigate();

    const location = useLocation();

    const {

        login,

        isAuthenticated,

        loading,

    } = useAuth();

    const [email, setEmail] =
        useState("");

    const [password, setPassword] =
        useState("");

    const [showPassword, setShowPassword] =
        useState(false);

    const [submitting, setSubmitting] =
        useState(false);

    const [error, setError] =
        useState("");

    const submitLock = useRef(false);

    // Only allow internal administrator redirects.

    const requestedPath =
        location.state?.from;

    const redirectPath =

        typeof requestedPath === "string"

        && (
            requestedPath === "/admin"
            || requestedPath.startsWith("/admin/")
            || requestedPath.startsWith("/admin?")
        )

        && !requestedPath.startsWith("/admin/login")

        && !requestedPath.includes("\\")

        ? requestedPath

        : "/admin";

    // Submit administrator login.

    async function handleSubmit(

        event: SubmitEvent<HTMLFormElement>

    ) {

        event.preventDefault();

        if (submitLock.current) {

            return;
        }

        setError("");

        if (!email.trim() || !password) {

            setError(
                "Please enter your email and password."
            );

            return;
        }

        submitLock.current = true;

        setSubmitting(true);

        try {

            await login({

                email: email.trim(),

                password,

            });

            navigate(
                redirectPath,
                { replace: true }
            );

        } catch (requestError) {

            if (axios.isAxiosError(requestError)) {

                const status =
                    requestError.response?.status;

                if (status === 401) {

                    setError(
                        "Invalid email or password."
                    );

                } else if (status === 403) {

                    setError(
                        "Security verification failed. Please try again."
                    );

                } else if (status === 429) {

                    setError(
                        "Too many login attempts. Please try again later."
                    );

                } else if (
                    !requestError.response
                ) {

                    setError(
                        "Unable to connect to the server. Please check your connection."
                    );

                } else {

                    setError(
                        "Login failed. Please try again."
                    );
                }

            } else {

                setError(

                    requestError instanceof Error

                        ? requestError.message

                        : "An unexpected error occurred."
                );
            }

        } finally {

            setPassword("");

            setShowPassword(false);

            setSubmitting(false);

            submitLock.current = false;
        }
    }

    if (loading) {

        return (

            <div className="al-page">

                <div className="al-loading">

                    <LoaderCircle
                        className="al-spinner"
                        size={28}
                    />

                    <p>
                        Checking your session...
                    </p>

                </div>

            </div>
        );
    }

    if (isAuthenticated) {

        return (

            <Navigate
                to={redirectPath}
                replace
            />
        );
    }

    return (

        <main className="al-page">

            <section className="al-card">

                <header className="al-header">

                    <div className="al-logo">

                        <ShieldCheck size={32} />

                    </div>

                    <h1>Glow Studio</h1>

                    <h2>Administrator Login</h2>

                    <p>
                        Sign in to manage your salon.
                    </p>

                </header>

                {error && (

                    <div
                        className="al-error"
                        role="alert"
                    >

                        <AlertCircle size={20} />

                        <span>{error}</span>

                    </div>
                )}

                <form

                    className="al-form"

                    onSubmit={handleSubmit}

                >

                    <div className="al-field">

                        <label htmlFor="admin-email">

                            Email address

                        </label>

                        <div className="al-input-wrapper">

                            <Mail size={19} />

                            <input

                                id="admin-email"

                                type="email"

                                name="email"

                                placeholder="Enter your email"

                                value={email}

                                onChange={(event) => {

                                    setEmail(
                                        event.target.value
                                    );
                                }}

                                autoComplete="username"

                                maxLength={254}

                                disabled={submitting}

                                required

                            />

                        </div>

                    </div>

                    <div className="al-field">

                        <label htmlFor="admin-password">

                            Password

                        </label>

                        <div className="al-input-wrapper">

                            <LockKeyhole size={19} />

                            <input

                                id="admin-password"

                                name="password"

                                type={
                                    showPassword
                                        ? "text"
                                        : "password"
                                }

                                placeholder="Enter your password"

                                value={password}

                                onChange={(event) => {

                                    setPassword(
                                        event.target.value
                                    );
                                }}

                                autoComplete="current-password"

                                maxLength={72}

                                disabled={submitting}

                                required

                            />

                            <button

                                type="button"

                                className="al-password-toggle"

                                aria-label={
                                    showPassword
                                        ? "Hide password"
                                        : "Show password"
                                }

                                aria-pressed={showPassword}

                                disabled={submitting}

                                onClick={() => {

                                    setShowPassword(
                                        (previous) => !previous
                                    );
                                }}

                            >

                                {showPassword

                                    ? <EyeOff size={19} />

                                    : <Eye size={19} />
                                }

                            </button>

                        </div>

                    </div>

                    <button

                        type="submit"

                        className="al-submit"

                        disabled={submitting}

                    >

                        {submitting ? (

                            <>

                                <LoaderCircle

                                    size={19}

                                    className="al-spinner"

                                />

                                Signing in...

                            </>

                        ) : (

                            "Sign In"
                        )}

                    </button>

                </form>

                <div className="al-divider" />

                <Link

                    to="/"

                    className="al-back-link"

                >

                    <ArrowLeft size={17} />

                    Back to Glow Studio

                </Link>

                <footer className="al-footer">

                    <LockKeyhole size={14} />

                    Secure administrator access

                </footer>

            </section>

        </main>
    );
}