import { Link } from "react-router-dom";

import {
    Scissors,
    Users,
    Clock,
    CalendarDays,
    ArrowRight,
    LayoutDashboard,
    Database,
    Headset,
} from "lucide-react";

import "./AdminPage.css";

const adminModules = [
    {
        title: "Service Management",
        description:
            "Create, update and manage salon services, prices and durations.",
        path: "/admin/services",
        icon: Scissors,
        color: "purple",
    },
    {
        title: "Stylist Management",
        description:
            "Manage stylists and assign the services they are qualified to perform.",
        path: "/admin/stylists",
        icon: Users,
        color: "blue",
    },
    {
        title: "Schedule Management",
        description:
            "Configure stylist working hours, weekly offs and break periods.",
        path: "/admin/schedules",
        icon: Clock,
        color: "green",
    },
    {
        title: "Holiday Management",
        description:
            "Manage salon-wide closures and individual stylist holidays.",
        path: "/admin/holidays",
        icon: CalendarDays,
        color: "orange",
    },
    {
        title: "Knowledge Management",
        description:
            "Upload and manage FAQs, salon policies, price lists and documents for the AI assistant.",
        path: "/admin/knowledge",
        icon: Database,
        color: "indigo",
    },
    {
        title: "Human Handover Management",
        description:
            "View customer assistance requests, assign staff, manage follow-ups and resolve customer issues.",
        path: "/admin/handovers",
        icon: Headset,
        color: "pink",
    },
];

function AdminPage() {

    return (

        <div className="admin-page">

            {/* Dashboard Header */}
            <div className="admin-header">

                <div>

                    <div className="admin-heading">

                        <LayoutDashboard size={30} />

                        <h1>Admin Dashboard</h1>

                    </div>

                    <p>
                        Manage Glow Studio's services,
                        stylists, schedules, holidays,
                        AI knowledge base and customer
                        assistance requests.
                    </p>

                </div>

            </div>

            {/* Welcome Section */}
            <div className="admin-welcome">

                <h2>Welcome to Glow Studio</h2>

                <p>
                    Configure your salon operations,
                    AI assistant and customer support
                    from one place.
                    Select a management module
                    below to get started.
                </p>

            </div>

            {/* Management Modules */}
            <div className="admin-section-header">

                <h2>Salon Management</h2>

                <p>
                    Configure and manage your salon resources,
                    AI knowledge documents and customer
                    assistance requests.
                </p>

            </div>

            <div className="admin-grid">

                {adminModules.map((module) => {

                    const Icon = module.icon;

                    return (

                        <Link
                            key={module.path}
                            to={module.path}
                            className="admin-card"
                        >

                            <div
                                className={
                                    `admin-card-icon ${module.color}`
                                }
                            >

                                <Icon size={26} />

                            </div>

                            <h3>{module.title}</h3>

                            <p>{module.description}</p>

                            <div className="admin-card-footer">

                                <span>Manage</span>

                                <ArrowRight size={18} />

                            </div>

                        </Link>

                    );
                })}

            </div>

        </div>

    );
}

export default AdminPage;