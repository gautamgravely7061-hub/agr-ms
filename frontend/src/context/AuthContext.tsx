import { createContext, useContext, useState, type ReactNode } from "react";
import { authApi } from "../api/authApi";
import {
  loadStoredSession,
  saveStoredSession,
  type StoredSession,
} from "../api/client";
import type { AuthResponse } from "../types/auth";

interface AuthContextValue {
  session: StoredSession | null;
  setAuthSession: (response: AuthResponse) => void;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<StoredSession | null>(() => loadStoredSession());

  const setAuthSession = (response: AuthResponse) => {
    const next: StoredSession = {
      accessToken: response.accessToken,
      refreshToken: response.refreshToken,
      user: response.user,
    };
    saveStoredSession(next);
    setSession(next);
  };

  const logout = async () => {
    try {
      await authApi.logout(session?.refreshToken);
    } catch {
      // Clear local session even if server request fails
    } finally {
      saveStoredSession(null);
      setSession(null);
    }
  };

  return (
    <AuthContext.Provider value={{ session, setAuthSession, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used inside AuthProvider");
  }
  return ctx;
}
