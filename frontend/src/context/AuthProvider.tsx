import {
    useCallback,
    useEffect,
    useMemo,
    useRef,
    useState,
} from "react";

import type {
    ReactNode
} from "react";

import axios from "axios";

import { AuthContext } from "./AuthContext";

import {
    loginAdmin,
    logoutAdmin,
    getCurrentAdmin,
} from "../services/authService";

import {
    clearCsrfToken
} from "../services/api";

import type {
    AdminAuthResponse,
    AdminLoginRequest,
} from "../types/auth";

interface AuthProviderProps {

    children: ReactNode;
}

export default function AuthProvider({

    children,

}: AuthProviderProps) {

    const [admin, setAdmin] =
        useState<AdminAuthResponse | null>(
            null
        );

    const [loading, setLoading] =
        useState(true);

    const [authError, setAuthError] =
        useState<string | null>(null);

    const operationId = useRef(0);

    const operationLock = useRef(false);

    // Restore or verify administrator session.

    const refreshAdmin = useCallback(

        async (signal?: AbortSignal) => {

            if (operationLock.current) {

                return;
            }

            const currentOperation =
                ++operationId.current;

            setLoading(true);

            setAuthError(null);

            try {

                const response =
                    await getCurrentAdmin(signal);

                if (
                    signal?.aborted
                    || currentOperation !== operationId.current
                ) {

                    return;
                }

                if (
                    response.authenticated
                    && response.role === "ADMIN"
                ) {

                    setAdmin(response);

                } else {

                    setAdmin(null);
                }

            } catch (error) {

                if (
                    signal?.aborted
                    || currentOperation !== operationId.current
                ) {

                    return;
                }

                setAdmin(null);

                if (
                    axios.isAxiosError(error)
                    && error.response?.status === 401
                ) {

                    return;
                }

                setAuthError(
                    "Unable to verify your session. Please check the backend connection."
                );

            } finally {

                if (
                    !signal?.aborted
                    && currentOperation === operationId.current
                ) {

                    setLoading(false);
                }
            }
        },

        []
    );

    // Check session when application starts.
    // Deferred execution avoids synchronous state
    // updates inside the effect.

    useEffect(() => {

        const controller =
            new AbortController();

        const timer = window.setTimeout(() => {

            void refreshAdmin(
                controller.signal
            );

        }, 0);

        return () => {

            window.clearTimeout(timer);

            controller.abort();
        };

    }, [refreshAdmin]);

    // Handle expired or invalid sessions.

    useEffect(() => {

        const handleUnauthorized = () => {

            operationId.current++;

            clearCsrfToken();

            setAdmin(null);

            setLoading(false);

            setAuthError(null);
        };

        window.addEventListener(

            "glow:unauthorized",

            handleUnauthorized
        );

        return () => {

            window.removeEventListener(

                "glow:unauthorized",

                handleUnauthorized
            );
        };

    }, []);

    // Administrator login.

    const login = useCallback(

        async (
            request: AdminLoginRequest
        ): Promise<AdminAuthResponse> => {

            if (operationLock.current) {

                throw new Error(
                    "An authentication operation is already running."
                );
            }

            operationLock.current = true;

            const currentOperation =
                ++operationId.current;

            setAuthError(null);

            try {

                const response =
                    await loginAdmin(request);

                if (
                    !response.authenticated
                    || response.role !== "ADMIN"
                ) {

                    throw new Error(
                        "Administrator authentication failed."
                    );
                }

                if (
                    currentOperation !== operationId.current
                ) {

                    throw new Error(
                        "Authentication session changed."
                    );
                }

                setAdmin(response);

                return response;

            } catch (error) {

                setAdmin(null);

                throw error;

            } finally {

                operationLock.current = false;

                setLoading(false);
            }
        },

        []
    );

    // Administrator logout.

    const logout = useCallback(

        async (): Promise<void> => {

            if (operationLock.current) {

                throw new Error(
                    "An authentication operation is already running."
                );
            }

            operationLock.current = true;

            operationId.current++;

            setAuthError(null);

            try {

                await logoutAdmin();

                setAdmin(null);

            } catch (error) {

                if (
                    axios.isAxiosError(error)
                    && error.response?.status === 401
                ) {

                    setAdmin(null);

                    return;
                }

                // Do not claim logout succeeded when
                // the server could not be reached.

                throw error;

            } finally {

                operationLock.current = false;

                setLoading(false);
            }
        },

        []
    );

    // Verify administrator session when returning
    // to the browser tab.

    useEffect(() => {

        if (!admin) {

            return;
        }

        let controller: AbortController | null = null;

        const verifySession = async () => {

            if (

                document.visibilityState !== "visible"

                || operationLock.current

            ) {

                return;
            }

            controller?.abort();

            const currentController =
                new AbortController();

            controller = currentController;

            const currentOperation =
                operationId.current;

            try {

                const response =
                    await getCurrentAdmin(
                        currentController.signal
                    );

                if (

                    currentController.signal.aborted

                    || currentOperation !== operationId.current

                    || operationLock.current

                ) {

                    return;
                }

                if (

                    !response.authenticated

                    || response.role !== "ADMIN"

                ) {

                    clearCsrfToken();

                    setAdmin(null);
                }

            } catch (error) {

                if (

                    currentController.signal.aborted

                    || currentOperation !== operationId.current

                    || operationLock.current

                ) {

                    return;
                }

                if (

                    axios.isAxiosError(error)

                    && error.response?.status === 401

                ) {

                    clearCsrfToken();

                    setAdmin(null);

                    setAuthError(null);
                }
            }
        };

        const handleVisibilityChange = () => {

            if (document.visibilityState === "visible") {

                void verifySession();
            }
        };

        document.addEventListener(

            "visibilitychange",

            handleVisibilityChange
        );

        return () => {

            controller?.abort();

            document.removeEventListener(

                "visibilitychange",

                handleVisibilityChange
            );
        };

    }, [admin]);

    // Authentication context value.

    const value = useMemo(

        () => ({

            admin,

            isAuthenticated:
                admin?.authenticated === true
                && admin.role === "ADMIN",

            loading,

            authError,

            login,

            logout,

            refreshAdmin,

        }),

        [
            admin,
            loading,
            authError,
            login,
            logout,
            refreshAdmin,
        ]
    );

    return (

        <AuthContext.Provider value={value}>

            {children}

        </AuthContext.Provider>
    );
}