import {
    useRef,
    useState,
} from "react";

import {
    BrowserRouter,
    Routes,
    Route,
    NavLink,
    useNavigate,
} from "react-router-dom";

import {
    Scissors,
    ShieldCheck,
    LayoutDashboard,
    CircleUserRound,
    LogOut,
    LoaderCircle,
    Menu,
    X,
    AlertCircle,
} from "lucide-react";

// Authentication Hook
import { useAuth } from "./hooks/useAuth";

// Public Pages
import HomePage from "./Pages/HomePage";
import BookingPage from "./Pages/BookingPage";
import ChatPage from "./Pages/ChatPage";
import ManageBookingPage from "./Pages/ManageBookingPage";

// Administrator Dashboard
import AdminPage from "./Pages/AdminPage";

// Administrator Authentication
import AdminLoginPage from "./Pages/AdminLoginPage";
import ProtectedRoute from "./components/ProtectedRoute";

// Knowledge Management
import KnowledgeManagementPage from "./Pages/KnowledgeManagementPage";

// Human Handover Management
import HandoverManagementPage from "./Pages/HandoverManagementPage";

// Daily Appointment Management
import AdminDayViewPage from "./Pages/AdminDayViewPage";

// Appointment Reminder Management
import ReminderManagementPage from "./Pages/ReminderManagementPage";

// Administrator Management Pages
import ServicesPage from "./Pages/admin/ServicesPage";
import StylistsPage from "./Pages/admin/StylistsPage";
import SchedulePage from "./Pages/admin/SchedulePage";
import HolidaysPage from "./Pages/admin/HolidaysPage";

import "./App.css";


// Application Navigation

function AppNavigation() {

    const navigate = useNavigate();

    const {
        admin,
        isAuthenticated,
        loading,
        logout,
    } = useAuth();

    const [loggingOut, setLoggingOut] =
        useState(false);

    const [menuOpen, setMenuOpen] =
        useState(false);

    const [logoutError, setLogoutError] =
        useState("");

    const logoutLock = useRef(false);


    // Close mobile navigation

    function closeMenu() {

        setMenuOpen(false);
    }


    // Administrator logout

    async function handleLogout() {

        if (logoutLock.current) {

            return;
        }

        const confirmed = window.confirm(

            "Are you sure you want to log out?"
        );

        if (!confirmed) {

            return;
        }

        logoutLock.current = true;

        setLoggingOut(true);

        setLogoutError("");

        try {

            await logout();

            setMenuOpen(false);

            navigate(
                "/admin/login",
                { replace: true }
            );

        } catch {

            setLogoutError(

                "Unable to log out securely. Please check your connection and try again."
            );

        } finally {

            setLoggingOut(false);

            logoutLock.current = false;
        }
    }


    return (

        <>

            <nav className="navbar">

                <div className="navbar-container">

                    {/* Brand */}

                    <NavLink
                        to="/"
                        className="brand"
                        onClick={closeMenu}
                    >

                        <Scissors size={25} />

                        <span>Glow Studio</span>

                    </NavLink>


                    {/* Mobile Menu Button */}

                    <button
                        type="button"
                        className="mobile-menu-button"
                        aria-label={
                            menuOpen
                                ? "Close navigation"
                                : "Open navigation"
                        }
                        aria-expanded={menuOpen}
                        aria-controls="glow-navigation"
                        onClick={() => {

                            setMenuOpen(
                                (previous) => !previous
                            );
                        }}
                    >

                        {menuOpen

                            ? <X size={25} />

                            : <Menu size={25} />

                        }

                    </button>


                    {/* Navigation Links */}

                    <div
                        id="glow-navigation"
                        className={
                            `nav-links ${
                                menuOpen ? "nav-open" : ""
                            }`
                        }
                    >

                        <NavLink
                            to="/"
                            end
                            onClick={closeMenu}
                        >

                            Home

                        </NavLink>

                        <NavLink
                            to="/book"
                            onClick={closeMenu}
                        >

                            Book Appointment

                        </NavLink>

                        <NavLink
                            to="/manage-booking"
                            onClick={closeMenu}
                        >

                            Manage Booking

                        </NavLink>

                        <NavLink
                            to="/chat"
                            onClick={closeMenu}
                        >

                            AI Assistant

                        </NavLink>


                        {/* Authentication Loading */}

                        {loading ? (

                            <span className="nav-auth-loading">

                                <LoaderCircle
                                    size={17}
                                    className="nav-spinner"
                                />

                                Checking session

                            </span>

                        ) : isAuthenticated ? (

                            <>

                                {/* Admin Dashboard */}

                                <NavLink
                                    to="/admin"
                                    className="nav-admin-link"
                                    onClick={closeMenu}
                                >

                                    <LayoutDashboard size={17} />

                                    Dashboard

                                </NavLink>


                                {/* Administrator Details */}

                                <div className="nav-admin-user">

                                    <CircleUserRound size={21} />

                                    <span>

                                        {admin?.name || "Administrator"}

                                    </span>

                                </div>


                                {/* Logout Button */}

                                <button
                                    type="button"
                                    className="nav-logout-button"
                                    disabled={loggingOut}
                                    onClick={() => {

                                        void handleLogout();
                                    }}
                                >

                                    {loggingOut ? (

                                        <>

                                            <LoaderCircle
                                                size={17}
                                                className="nav-spinner"
                                            />

                                            Logging out...

                                        </>

                                    ) : (

                                        <>

                                            <LogOut size={17} />

                                            Logout

                                        </>

                                    )}

                                </button>

                            </>

                        ) : (

                            /* Administrator Login */

                            <NavLink
                                to="/admin/login"
                                className="nav-admin-login"
                                onClick={closeMenu}
                            >

                                <ShieldCheck size={18} />

                                Admin Login

                            </NavLink>

                        )}

                    </div>

                </div>

            </nav>


            {/* Logout Error Message */}

            {logoutError && (

                <div
                    className="nav-error-message"
                    role="alert"
                >

                    <AlertCircle size={19} />

                    <span>{logoutError}</span>

                    <button
                        type="button"
                        aria-label="Dismiss error"
                        onClick={() => {

                            setLogoutError("");
                        }}
                    >

                        <X size={18} />

                    </button>

                </div>

            )}

        </>
    );
}


// Main Application

function App() {

    return (

        <BrowserRouter>

            <div className="app">

                {/* Navigation Bar */}

                <AppNavigation />


                {/* Page Routes */}

                <main className="main-content">

                    <Routes>

                        {/* Public Customer Pages */}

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

                        <Route
                            path="/chat"
                            element={<ChatPage />}
                        />


                        {/* Public Administrator Login */}

                        <Route
                            path="/admin/login"
                            element={<AdminLoginPage />}
                        />


                        {/* Protected Administrator Pages */}

                        <Route element={<ProtectedRoute />}>

                            <Route
                                path="/admin"
                                element={<AdminPage />}
                            />

                            <Route
                                path="/admin/services"
                                element={<ServicesPage />}
                            />

                            <Route
                                path="/admin/stylists"
                                element={<StylistsPage />}
                            />

                            <Route
                                path="/admin/schedules"
                                element={<SchedulePage />}
                            />

                            <Route
                                path="/admin/holidays"
                                element={<HolidaysPage />}
                            />

                            <Route
                                path="/admin/knowledge"
                                element={<KnowledgeManagementPage />}
                            />

                            <Route
                                path="/admin/handovers"
                                element={<HandoverManagementPage />}
                            />

                            <Route
                                path="/admin/day-view"
                                element={<AdminDayViewPage />}
                            />

                            {/* Appointment Reminder Management */}

                            <Route
                                path="/admin/reminders"
                                element={<ReminderManagementPage />}
                            />

                        </Route>


                        {/* Invalid URL */}

                        <Route
                            path="*"
                            element={

                                <div className="app-not-found">

                                    <h1>404</h1>

                                    <h2>Page Not Found</h2>

                                    <p>
                                        The page you are looking for
                                        does not exist.
                                    </p>

                                    <NavLink to="/">

                                        Back to Home

                                    </NavLink>

                                </div>
                            }
                        />

                    </Routes>

                </main>

            </div>

        </BrowserRouter>
    );
}

export default App;