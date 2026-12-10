import {
    BrowserRouter,
    Routes,
    Route,
    NavLink,
} from "react-router-dom";

import HomePage from "./Pages/HomePage";
import BookingPage from "./Pages/BookingPage";
import ChatPage from "./Pages/ChatPage";
import AdminPage from "./Pages/AdminPage";
import ManageBookingPage from "./Pages/ManageBookingPage";

// Knowledge Management
import KnowledgeManagementPage from "./Pages/KnowledgeManagementPage";

// Human Handover Management
import HandoverManagementPage from "./Pages/HandoverManagementPage";

// Daily Appointment Management
import AdminDayViewPage from "./Pages/AdminDayViewPage";

import ServicesPage from "./Pages/admin/ServicesPage";
import StylistsPage from "./Pages/admin/StylistsPage";
import SchedulePage from "./Pages/admin/SchedulePage";
import HolidaysPage from "./Pages/admin/HolidaysPage";

import "./App.css";

function App() {
    return (
        <BrowserRouter>

            <div className="app">

                {/* Navigation Bar */}

                <nav className="navbar">

                    <div className="brand">
                        Glow Studio
                    </div>

                    <div className="nav-links">

                        <NavLink to="/" end>
                            Home
                        </NavLink>

                        <NavLink to="/book">
                            Book Appointment
                        </NavLink>

                        <NavLink to="/manage-booking">
                            Manage Booking
                        </NavLink>

                        <NavLink to="/chat">
                            AI Assistant
                        </NavLink>

                        <NavLink to="/admin">
                            Admin
                        </NavLink>

                    </div>

                </nav>

                {/* Page Routes */}

                <main className="main-content">

                    <Routes>

                        {/* Public Pages */}

                        <Route
                            path="/"
                            element={<HomePage />}
                        />

                        <Route
                            path="/book"
                            element={<BookingPage />}
                        />

                        <Route
                            path="/manage-booking"
                            element={<ManageBookingPage />}
                        />

                        {/* AI Assistant */}

                        <Route
                            path="/chat"
                            element={<ChatPage />}
                        />

                        {/* Admin Dashboard */}

                        <Route
                            path="/admin"
                            element={<AdminPage />}
                        />

                        {/* Service Management */}

                        <Route
                            path="/admin/services"
                            element={<ServicesPage />}
                        />

                        {/* Stylist Management */}

                        <Route
                            path="/admin/stylists"
                            element={<StylistsPage />}
                        />

                        {/* Schedule Management */}

                        <Route
                            path="/admin/schedules"
                            element={<SchedulePage />}
                        />

                        {/* Holiday Management */}

                        <Route
                            path="/admin/holidays"
                            element={<HolidaysPage />}
                        />

                        {/* Knowledge Management */}

                        <Route
                            path="/admin/knowledge"
                            element={<KnowledgeManagementPage />}
                        />

                        {/* Human Handover Management */}

                        <Route
                            path="/admin/handovers"
                            element={<HandoverManagementPage />}
                        />

                        {/* Daily Appointment Management */}

                        <Route
                            path="/admin/day-view"
                            element={<AdminDayViewPage />}
                        />

                        {/* Invalid URL */}

                        <Route
                            path="*"
                            element={
                                <h1>404 - Page Not Found</h1>
                            }
                        />

                    </Routes>

                </main>

            </div>

        </BrowserRouter>
    );
}

export default App;