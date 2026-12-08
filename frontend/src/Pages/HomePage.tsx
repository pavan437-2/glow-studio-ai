import { useEffect, useState } from "react";

import { Link } from "react-router-dom";

import api from "../services/api";


function HomePage() {

    const [backendStatus, setBackendStatus] =
        useState("Checking backend connection...");


    useEffect(() => {

        let cancelled = false;

        async function checkBackend() {

            try {

                const response = await api.get("/health");

                if (!cancelled) {

                    setBackendStatus(
                        response.data.status === "UP"
                            ? "Backend connected successfully"
                            : "Backend is unavailable"
                    );
                }

            } catch {

                if (!cancelled) {

                    setBackendStatus(
                        "Unable to connect to backend"
                    );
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

            <h1>Welcome to Glow Studio</h1>

            <p>
                Your AI-powered salon booking assistant.
            </p>

            <p>
                Explore our salon services, choose your
                preferred stylist and book an appointment
                at your convenient time.
            </p>

            <div style={{ margin: "24px 0" }}>

                <Link
                    to="/book"
                    style={{
                        display: "inline-block",
                        padding: "14px 24px",
                        background: "#7c3aed",
                        color: "white",
                        borderRadius: "8px",
                        textDecoration: "none",
                        fontWeight: 600
                    }}
                >
                    Book an Appointment
                </Link>

            </div>

            <div style={{ marginTop: "24px" }}>

                <h3>System Status</h3>

                <p>{backendStatus}</p>

            </div>

        </div>
    );
}

export default HomePage;