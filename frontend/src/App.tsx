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
import ServicesPage from "./Pages/admin/ServicesPage";

import "./App.css";

function App() {
    return (
        <BrowserRouter>
            <div className="app">

                {/* Navigation Bar */}
                <nav className="navbar">

                    <NavLink to="/" className="logo">
                        Glow Studio
                    </NavLink>

                    <div className="nav-links">

                        <NavLink to="/" end>
                            Home
                        </NavLink>

                        <NavLink to="/book">
                            Book Appointment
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

                        <Route
                            path="/"
                            element={<HomePage />}
                        />

                        <Route
                            path="/book"
                            element={<BookingPage />}
                        />

                        <Route
                            path="/chat"
                            element={<ChatPage />}
                        />

                        <Route
                            path="/admin"
                            element={<AdminPage />}
                        />

                        <Route
                            path="/admin/services"
                            element={<ServicesPage />}
                        />

                        <Route
                            path="*"
                            element={<h2>404 - Page Not Found</h2>}
                        />

                    </Routes>
                </main>

            </div>
        </BrowserRouter>
    );
}

export default App;