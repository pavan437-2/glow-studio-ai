import axios from "axios";

import type {
    CsrfTokenResponse
} from "../types/auth";

const BASE_URL =
    import.meta.env.VITE_API_URL ||
    "http://localhost:8080/api";

// Main API client

const api = axios.create({

    baseURL: BASE_URL,

    withCredentials: true,

    timeout: 30000,

});

// Separate client for retrieving CSRF tokens.
// This avoids recursive interceptor calls.

const csrfClient = axios.create({

    baseURL: BASE_URL,

    withCredentials: true,

    timeout: 15000,

});

// CSRF token stored only in memory.

let csrfToken: CsrfTokenResponse | null = null;

let csrfRequest: Promise<CsrfTokenResponse> | null = null;

let csrfGeneration = 0;

// Clear cached CSRF token.

export function clearCsrfToken(): void {

    csrfGeneration++;

    csrfToken = null;

    csrfRequest = null;
}

// Retrieve CSRF token.

export async function getCsrfToken(
    forceRefresh = false
): Promise<CsrfTokenResponse> {

    if (forceRefresh) {

        clearCsrfToken();
    }

    if (csrfToken) {

        return csrfToken;
    }

    if (csrfRequest) {

        return csrfRequest;
    }

    const generation = csrfGeneration;

    const request = csrfClient

        .get<CsrfTokenResponse>("/auth/csrf")

        .then((response) => {

            const token = response.data;

            if (!token.token || !token.headerName) {

                throw new Error(
                    "Invalid CSRF token response."
                );
            }

            if (generation !== csrfGeneration) {

                throw new Error(
                    "Authentication session changed. Please try again."
                );
            }

            csrfToken = token;

            return token;
        })

        .finally(() => {

            if (csrfRequest === request) {

                csrfRequest = null;
            }
        });

    csrfRequest = request;

    return request;
}

// Automatically attach CSRF tokens.

api.interceptors.request.use(

    async (config) => {

        const method = (
            config.method || "get"
        ).toUpperCase();

        const safeMethods = [
            "GET",
            "HEAD",
            "OPTIONS",
            "TRACE",
        ];

        if (!safeMethods.includes(method)) {

            const token = await getCsrfToken();

            config.headers.set(
                token.headerName,
                token.token
            );
        }

        return config;
    },

    (error) => Promise.reject(error)
);

// Identify protected administrator API requests.

function isProtectedAdminRequest(
    url: string
): boolean {

    const path = url.split("?")[0];

    const protectedPrefixes = [

        "/admin",

        "/services",

        "/stylists",

        "/schedules",

        "/holidays",

        "/knowledge",

    ];

    const publicPaths = [

        "/services/active",

        "/stylists/eligible",

    ];

    if (publicPaths.includes(path)) {

        return false;
    }

    return protectedPrefixes.some(

        (prefix) =>

            path === prefix

            || path.startsWith(`${prefix}/`)
    );
}

// Handle authentication and CSRF failures.

api.interceptors.response.use(

    (response) => response,

    (error) => {

        if (axios.isAxiosError(error)) {

            const status =
                error.response?.status;

            const requestUrl =
                error.config?.url || "";

            // Only protected administrator requests
            // should trigger administrator logout.

            if (

                status === 401

                && isProtectedAdminRequest(
                    requestUrl
                )

            ) {

                clearCsrfToken();

                window.dispatchEvent(

                    new Event(
                        "glow:unauthorized"
                    )
                );
            }

            // Clear cached CSRF token on forbidden requests.

            if (status === 403) {

                clearCsrfToken();
            }
        }

        // Never automatically repeat a booking,
        // cancellation or other write operation.

        return Promise.reject(error);
    }
);

export default api;