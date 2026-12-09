import { useEffect, useState } from "react";
import { Link } from "react-router-dom";

import {
    Scissors,
    CalendarPlus,
    CalendarClock,
    Bot,
    LayoutDashboard,
    ArrowRight,
    Sparkles,
} from "lucide-react";

import api from "../services/api";

import "./HomePage.css";

const features = [
    {
        title: "Book Appointment",
        description:
            "Choose your preferred service, stylist and available time.",
        icon: CalendarPlus,
        path: "/book",
        buttonText: "Book now",
    },
    {
        title: "Manage Booking",
        description:
            "View, cancel or reschedule your existing appointments.",
        icon: CalendarClock,
        path: "/manage-booking",
        buttonText: "Manage booking",
    },
    {
        title: "AI Assistant",
        description:
            "Book and manage appointments through a conversation in English or Hinglish.",
        icon: Bot,
        path: "/chat",
        buttonText: "Start chatting",
    },
    {
        title: "Admin Dashboard",
        description:
            "Manage salon services, stylists, schedules and operations.",
        icon: LayoutDashboard,
        path: "/admin",
        buttonText: "Open dashboard",
    },
];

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

    const statusClass =
        backendStatus === "UP"
            ? "online"
            : backendStatus === "Checking..."
                ? "checking"
                : "offline";

    return (

        <main className="glow-home">

            {/* Hero Section */}

            <section className="gh-hero">

                <div className="gh-brand-icon">
                    <Scissors size={30} />
                </div>

                <h1>Welcome to Glow Studio</h1>

                <p className="gh-subtitle">
                    Your beauty, your style, your time.
                </p>

                <p className="gh-description">
                    Book appointments with your favourite
                    stylists, manage existing bookings,
                    or get assistance from our AI booking
                    assistant.
                </p>

                <div className="gh-hero-actions">

                    <Link
                        to="/book"
                        className="gh-primary-button"
                    >
                        <CalendarPlus size={19} />
                        Book Appointment
                    </Link>

                    <Link
                        to="/chat"
                        className="gh-secondary-button"
                    >
                        <Sparkles size={19} />
                        Chat with AI
                    </Link>

                </div>

            </section>

            {/* Main Features */}

            <section className="gh-features">

                <div className="gh-section-heading">

                    <h2>How can we help you?</h2>

                    <p>
                        Select an option to get started.
                    </p>

                </div>

                <div className="gh-feature-grid">

                    {features.map((feature) => {

                        const Icon = feature.icon;

                        return (

                            <Link
                                key={feature.path}
                                to={feature.path}
                                className="gh-feature-card"
                            >

                                <div className="gh-feature-icon">
                                    <Icon size={25} />
                                </div>

                                <h3>{feature.title}</h3>

                                <p>{feature.description}</p>

                                <div className="gh-card-link">

                                    {feature.buttonText}

                                    <ArrowRight size={17} />

                                </div>

                            </Link>
                        );
                    })}

                </div>

            </section>

            {/* Footer */}

            <footer className="gh-footer">

                <span>
                    © {new Date().getFullYear()} Glow Studio.
                    All rights reserved.
                </span>

                <div
                    className={`gh-system-status ${statusClass}`}
                    role="status"
                >

                    <span className="gh-status-dot" />

                    {
                        backendStatus === "UP"
                            ? "System online"
                            : backendStatus === "Checking..."
                                ? "Checking system..."
                                : "System unavailable"
                    }

                </div>

            </footer>

        </main>
    );
}