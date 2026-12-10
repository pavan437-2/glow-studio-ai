import {
    Navigate,
    Outlet,
    useLocation,
} from "react-router-dom";

import {
    LoaderCircle,
    ShieldAlert,
} from "lucide-react";

import { useAuth } from "../hooks/useAuth";

export default function ProtectedRoute() {

    const {

        isAuthenticated,

        loading,

        authError,

        refreshAdmin,

    } = useAuth();

    const location = useLocation();

    // Wait until backend verifies the session.

    if (loading) {

        return (

            <div
                style={{
                    minHeight: "60vh",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    gap: "12px",
                }}
            >

                <LoaderCircle size={24} />

                <p>
                    Verifying administrator session...
                </p>

            </div>
        );
    }

    // Backend unavailable.

    if (authError) {

        return (

            <div
                style={{
                    padding: "60px 20px",
                    textAlign: "center",
                }}
            >

                <ShieldAlert
                    size={40}
                    color="#dc2626"
                />

                <h2>
                    Unable to verify session
                </h2>

                <p>{authError}</p>

                <button
                    type="button"
                    onClick={() => {
                        void refreshAdmin();
                    }}
                >

                    Try Again

                </button>

            </div>
        );
    }

    // Redirect unauthenticated administrators.

    if (!isAuthenticated) {

        return (

            <Navigate

                to="/admin/login"

                replace

                state={{
                    from:
                        location.pathname
                        + location.search
                }}

            />
        );
    }

    // Render protected child routes.

    return <Outlet />;
}