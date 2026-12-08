import { Link } from "react-router-dom";

import {
    Scissors,
    Users,
} from "lucide-react";

function AdminPage() {

    const adminModules = [
        {
            title: "Service Management",
            description:
                "Add, edit and manage salon services.",
            path: "/admin/services",
            icon: Scissors,
        },
        {
            title: "Stylist Management",
            description:
                "Manage stylists and assign services.",
            path: "/admin/stylists",
            icon: Users,
        },
    ];

    return (
        <div
            style={{
                maxWidth: "1200px",
                margin: "0 auto",
                padding: "30px",
            }}
        >

            <h1>Glow Studio Admin Dashboard</h1>

            <p>
                Manage your salon services, stylists
                and appointments.
            </p>

            <div
                style={{
                    display: "grid",
                    gridTemplateColumns:
                        "repeat(auto-fit, minmax(240px, 1fr))",
                    gap: "20px",
                    marginTop: "30px",
                }}
            >

                {adminModules.map((module) => {

                    const Icon = module.icon;

                    return (

                        <div
                            key={module.path}
                            style={{
                                border: "1px solid #e2e8f0",
                                borderRadius: "12px",
                                padding: "24px",
                                background: "white",
                                color: "#1f2937",
                            }}
                        >

                            <Icon
                                size={30}
                                color="#7c3aed"
                            />

                            <h2>{module.title}</h2>

                            <p>{module.description}</p>

                            <Link to={module.path}>
                                Manage
                            </Link>

                        </div>

                    );
                })}

            </div>

        </div>
    );
}

export default AdminPage;