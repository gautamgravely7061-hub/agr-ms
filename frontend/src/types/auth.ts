export type UserRole = "FARMER" | "ADMIN";

export interface UserSummary {
  id: number;
  email: string;
  role: UserRole;
  fullName: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInMs: number;
  user: UserSummary;
}

export interface ProfileResponse {
  userId: number;
  email: string;
  role: UserRole;
  status: string;
  farmerProfileId: number | null;
  fullName: string;
  phone: string | null;
  addressLine: string | null;
  district: string | null;
  state: string | null;
  country: string | null;
  latitude: number | null;
  longitude: number | null;
  primaryLanguage: string;
}

export interface UpdateProfileRequest {
  fullName: string;
  phone?: string | null;
  addressLine?: string | null;
  district?: string | null;
  state?: string | null;
  country?: string | null;
  latitude?: number | null;
  longitude?: number | null;
  primaryLanguage?: string | null;
}

export interface ApiErrorPayload {
  status: number;
  error: string;
  message: string;
  fieldErrors?: Record<string, string> | null;
}
