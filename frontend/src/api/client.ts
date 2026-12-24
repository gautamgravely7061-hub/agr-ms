import type { ApiErrorPayload, AuthResponse } from "../types/auth";

export function resolveApiBaseUrl(raw?: string): string {
  const trimmed = raw?.trim();
  if (!trimmed) {
    return "/api/v1";
  }
  const normalized = trimmed.replace(/\/+$/, "");
  if (normalized.endsWith("/api/v1")) {
    return normalized;
  }
  if (/^https?:\/\/[^/]+$/i.test(normalized)) {
    return `${normalized}/api/v1`;
  }
  return normalized;
}

export const API_BASE_URL = resolveApiBaseUrl(
  import.meta.env.VITE_API_BASE_URL
);

const STORAGE_KEY = "agrms_auth_session";

export interface StoredSession {
  accessToken: string;
  refreshToken: string;
  user: AuthResponse["user"];
}

export function loadStoredSession(): StoredSession | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    return JSON.parse(raw) as StoredSession;
  } catch {
    return null;
  }
}

export function saveStoredSession(session: StoredSession | null): void {
  if (!session) {
    localStorage.removeItem(STORAGE_KEY);
    return;
  }
  localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
}

export class ApiClientError extends Error {
  status: number;
  fieldErrors?: Record<string, string> | null;

  constructor(status: number, message: string, fieldErrors?: Record<string, string> | null) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

async function tryRefreshSession(): Promise<StoredSession | null> {
  const current = loadStoredSession();
  if (!current?.refreshToken) return null;

  const response = await fetch(`${API_BASE_URL}/auth/refresh`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ refreshToken: current.refreshToken }),
  });

  if (!response.ok) {
    saveStoredSession(null);
    return null;
  }

  const data = (await response.json()) as AuthResponse;
  const updated: StoredSession = {
    accessToken: data.accessToken,
    refreshToken: data.refreshToken,
    user: data.user,
  };
  saveStoredSession(updated);
  return updated;
}

let lastWarmAt = 0;
let warmInFlight: Promise<boolean> | null = null;

/** Probes /health at most once every 30s to wake sleeping backends without redundant calls. */
export async function checkBackendHealthCached(): Promise<boolean> {
  const now = Date.now();
  if (now - lastWarmAt < 30_000 && warmInFlight) {
    return warmInFlight;
  }
  lastWarmAt = now;
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 8000);
  warmInFlight = fetch(`${API_BASE_URL}/health`, {
    cache: "no-store",
    signal: controller.signal,
  })
    .then((res) => res.ok)
    .catch(() => false)
    .finally(() => clearTimeout(timeout));
  return warmInFlight;
}

export async function apiFetchRaw(
  path: string,
  options: RequestInit = {},
  retryOnUnauthorized = true
): Promise<Response> {
  const session = loadStoredSession();
  const headers = new Headers(options.headers);
  if (!headers.has("Content-Type") && options.body && !(options.body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
  }
  if (session?.accessToken && !headers.has("Authorization")) {
    headers.set("Authorization", `Bearer ${session.accessToken}`);
  }

  let response: Response;
  const fetchInit: RequestInit = {
    ...options,
    cache: options.cache ?? "no-store",
    headers,
  };
  try {
    response = await fetch(`${API_BASE_URL}${path}`, fetchInit);
  } catch {
    // Retry once after a short delay in case a free-tier cloud backend is waking from sleep
    await new Promise((resolve) => setTimeout(resolve, 1500));
    try {
      response = await fetch(`${API_BASE_URL}${path}`, fetchInit);
    } catch {
      throw new ApiClientError(
        0,
        `Unable to reach the backend API server (${API_BASE_URL}). If the cloud backend is waking up, please wait 30 seconds and try again.`
      );
    }
  }

  if (response.status === 401 && retryOnUnauthorized && session?.refreshToken && !path.startsWith("/auth/")) {
    const refreshed = await tryRefreshSession();
    if (refreshed) {
      return apiFetchRaw(path, options, false);
    }
  }

  if (!response.ok) {
    let message = `Request failed with HTTP ${response.status}`;
    let fieldErrors: Record<string, string> | null = null;
    try {
      const payload = (await response.json()) as ApiErrorPayload;
      if (payload.message) message = payload.message;
      if (payload.fieldErrors) fieldErrors = payload.fieldErrors;
    } catch {
      // Ignore non-JSON error bodies
    }
    throw new ApiClientError(response.status, message, fieldErrors);
  }

  return response;
}

export async function apiRequest<T>(
  path: string,
  options: RequestInit = {},
  retryOnUnauthorized = true
): Promise<T> {
  const response = await apiFetchRaw(path, options, retryOnUnauthorized);
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}
