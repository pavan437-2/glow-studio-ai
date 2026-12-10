export type AdminRole = "ADMIN";

export interface AdminLoginRequest {
    email: string;
    password: string;
}

export interface AdminAuthResponse {
    id: string;
    name: string;
    email: string;
    role: AdminRole;
    authenticated: boolean;
}

export interface CsrfTokenResponse {
    headerName: string;
    parameterName: string;
    token: string;
}