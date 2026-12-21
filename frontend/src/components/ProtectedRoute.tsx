import type { ReactNode } from "react";
import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import type { UserRole } from "../types/auth";

interface ProtectedRouteProps {
  allowedRoles: UserRole[];
  children: ReactNode;
}

export function ProtectedRoute({ allowedRoles, children }: ProtectedRouteProps) {
  const { session } = useAuth();
  const location = useLocation();

  if (!session) {
    const loginPath =
      allowedRoles.includes("ADMIN") && !allowedRoles.includes("FARMER")
        ? "/admin/login"
        : "/login";
    return (
      <Navigate to={loginPath} state={{ from: location.pathname }} replace />
    );
  }

  if (!allowedRoles.includes(session.user.role)) {
    const fallbackPath =
      session.user.role === "ADMIN" ? "/admin" : "/farmer/dashboard";
    return <Navigate to={fallbackPath} replace />;
  }

  return <>{children}</>;
}
