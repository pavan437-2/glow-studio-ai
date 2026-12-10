import api, {
    clearCsrfToken,
    getCsrfToken,
} from "./api";

import type {
    AdminLoginRequest,
    AdminAuthResponse,
} from "../types/auth";

// Authenticate administrator.

export async function loginAdmin(

    request: AdminLoginRequest

): Promise<AdminAuthResponse> {

    // Obtain a fresh token before authentication.

    await getCsrfToken(true);

    const response =
        await api.post<AdminAuthResponse>(

            "/auth/login",

            request
        );

    // Backend rotates the session and CSRF token
    // after successful authentication.

    clearCsrfToken();

    return response.data;
}

// Retrieve currently authenticated administrator.

export async function getCurrentAdmin(

    signal?: AbortSignal

): Promise<AdminAuthResponse> {

    const response =
        await api.get<AdminAuthResponse>(

            "/auth/me",

            { signal }
        );

    return response.data;
}

// Logout administrator.

export async function logoutAdmin(): Promise<void> {

    await getCsrfToken(true);

    await api.post("/auth/logout");

    clearCsrfToken();
}