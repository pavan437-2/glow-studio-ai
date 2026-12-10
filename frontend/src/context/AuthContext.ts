import { createContext } from "react";

import type {
    AdminAuthResponse,
    AdminLoginRequest,
} from "../types/auth";

export interface AuthContextValue {

    admin: AdminAuthResponse | null;

    isAuthenticated: boolean;

    loading: boolean;

    authError: string | null;

    login: (
        request: AdminLoginRequest
    ) => Promise<AdminAuthResponse>;

    logout: () => Promise<void>;

    refreshAdmin: () => Promise<void>;
}

export const AuthContext =
    createContext<AuthContextValue | undefined>(
        undefined
    );