import { useEffect, useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { authApi } from "../api/authApi";
import { API_BASE_URL, ApiClientError } from "../api/client";
import { Button, Card, ErrorState, StatusBadge, TextInput } from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { PublicLayout } from "../layouts/PublicLayout";

interface LoginPageProps {
  portal: "FARMER" | "ADMIN";
}

export function LoginPage({ portal }: LoginPageProps) {
  const { setAuthSession } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const isAdmin = portal === "ADMIN";

  useEffect(() => {
    // Pre-warm backend (helps wake sleeping free-tier cloud instances while user enters credentials)
    fetch(`${API_BASE_URL}/health`, { cache: "no-store" }).catch(() => {
      // Non-blocking warm-up probe
    });
  }, []);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const normalizedEmail = email.trim();
      const response = isAdmin
        ? await authApi.loginAdmin({ email: normalizedEmail, password })
        : await authApi.loginFarmer({ email: normalizedEmail, password });
      setAuthSession(response);
      showToast({
        variant: "success",
        title: "Signed in",
        message: `Welcome back, ${response.user.fullName}.`,
      });
      navigate(isAdmin ? "/admin" : "/farmer/dashboard");
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Unable to sign in right now."
      );
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <PublicLayout>
      <div className="auth-container">
        <Card
          title={isAdmin ? "Administrator Sign In" : "Farmer Sign In"}
          subtitle={
            isAdmin
              ? "Restricted governance portal for administrators."
              : "Access your farm workspace, crops, soil tests, and advisories."
          }
          action={
            <StatusBadge tone="primary">
              {isAdmin ? "ADMIN" : "FARMER"}
            </StatusBadge>
          }
        >
          <form onSubmit={handleSubmit} className="form-stack">
            {error && <ErrorState message={error} />}

            <TextInput
              label="Email Address"
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com"
            />

            <TextInput
              label="Password"
              type="password"
              required
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter your password"
            />

            <Button type="submit" loading={submitting}>
              Sign In
            </Button>
          </form>

          <div className="auth-links">
            <Link to="/forgot-password">Forgot password?</Link>
            {!isAdmin && <Link to="/register">New farmer? Register</Link>}
          </div>
        </Card>
      </div>
    </PublicLayout>
  );
}
