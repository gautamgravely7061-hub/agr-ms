import { apiRequest } from "./client";
import type {
  AuthResponse,
  ProfileResponse,
  UpdateProfileRequest,
} from "../types/auth";

export interface RegisterPayload {
  fullName: string;
  email: string;
  password: string;
  confirmPassword: string;
  phone: string;
  addressLine: string;
  district?: string;
  state?: string;
  country?: string;
}

export interface AvailabilityResponse {
  emailRegistered: boolean;
  phoneRegistered: boolean;
}

export interface LoginPayload {
  email: string;
  password: string;
}

export interface MessageResponse {
  message: string;
}

export const authApi = {
  checkAvailability: (params: { email?: string; phone?: string }) => {
    const query = new URLSearchParams();
    if (params.email?.trim()) query.set("email", params.email.trim());
    if (params.phone?.trim()) query.set("phone", params.phone.trim());
    return apiRequest<AvailabilityResponse>(
      `/auth/check-availability?${query.toString()}`
    );
  },

  registerFarmer: (payload: RegisterPayload) =>
    apiRequest<AuthResponse>("/auth/register", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  loginFarmer: (payload: LoginPayload) =>
    apiRequest<AuthResponse>("/auth/login", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  loginAdmin: (payload: LoginPayload) =>
    apiRequest<AuthResponse>("/auth/admin/login", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  logout: (refreshToken?: string) =>
    apiRequest<MessageResponse>("/auth/logout", {
      method: "POST",
      body: JSON.stringify({ refreshToken: refreshToken ?? null }),
    }),

  forgotPassword: (email: string) =>
    apiRequest<MessageResponse>("/auth/forgot-password", {
      method: "POST",
      body: JSON.stringify({ email }),
    }),

  resetPassword: (token: string, newPassword: string) =>
    apiRequest<MessageResponse>("/auth/reset-password", {
      method: "POST",
      body: JSON.stringify({ token, newPassword }),
    }),

  getMyProfile: () => apiRequest<ProfileResponse>("/me/profile"),

  updateMyProfile: (payload: UpdateProfileRequest) =>
    apiRequest<ProfileResponse>("/me/profile", {
      method: "PUT",
      body: JSON.stringify(payload),
    }),

  adminPing: () =>
    apiRequest<{ status: string; adminEmail: string; role: string; timestamp: string }>(
      "/admin/ping"
    ),
};
