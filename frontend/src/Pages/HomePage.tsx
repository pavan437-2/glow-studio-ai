import { useEffect, useState } from "react";
import { Link } from "react-router-dom";

import api from "../services/api";

export default function HomePage() {

    const [backendStatus, setBackendStatus] =
        useState("Checking...");

    useEffect(() => {

        let cancelled = false;

        async function checkBackend() {

            try {

                const response = await api.get("/health");

                if (!cancelled) {
                    setBackendStatus(response.data.status);
                }

            } catch {

                if (!cancelled) {
                    setBackendStatus("Unavailable");
                }
            }
        }

        void checkBackend();

        return () => {
            cancelled = true;
        };

    }, []);

    return (

        <div className="home-page">

            <section className="hero-section">

                <h1>Welcome to Glow Studio</h1>

                <p>
                    Your beauty, your style, your time.
                </p>

                <p>
                    Book appointments with your favourite
                    stylists, manage existing bookings,
                    or get assistance from our AI booking assistant.
                </p>

                <div className="home-actions">

                    <Link
                        to="/book"
                        className="primary-button"
                    >
                        Book Appointment
                    </Link>

                    <Link
                        to="/manage-booking"
                        className="secondary-button"
                    >
                        Manage Existing Booking
                    </Link>

                    <Link
                        to="/chat"
                        className="secondary-button"
                    >
                        Chat with AI Assistant
                    </Link>

                    <Link
                        to="/admin"
                        className="secondary-button"
                    >
                        Admin Dashboard
                    </Link>

                </div>

            </section>

            <section className="backend-status">

                <p>
                    Backend Status:{" "}

                    <strong
                        style={{
                            color:
                                backendStatus === "UP"
                                    ? "green"
                                    : backendStatus === "Checking..."
                                        ? "orange"
                                        : "red",
                        }}
                    >
                        {backendStatus}
                    </strong>

                </p>

            </section>

        </div>
    );
}