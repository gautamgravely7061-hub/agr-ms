import { useId, useRef, useState, type FormEvent } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { authApi } from "../api/authApi";
import { ApiClientError } from "../api/client";
import { Button, Card, ErrorState, FormField, TextInput } from "../components/ui";
import { useToast } from "../context/ToastContext";
import { PublicLayout } from "../layouts/PublicLayout";

function validateStrongPassword(value: string): string | undefined {
  if (!value) return "New password is required.";
  if (value.length < 8) return "Password must be at least 8 characters.";
  const missing: string[] = [];
  if (!/[A-Z]/.test(value)) missing.push("an uppercase letter");
  if (!/[a-z]/.test(value)) missing.push("a lowercase letter");
  if (!/[0-9]/.test(value)) missing.push("a number");
  if (!/[^A-Za-z0-9\s]/.test(value)) missing.push("a special character");
  if (missing.length > 0) {
    return `Password must include ${missing.join(", ")}.`;
  }
  return undefined;
}

export function ResetPasswordPage() {
  const { showToast } = useToast();
  const [searchParams] = useSearchParams();
  const passwordId = useId();
  const confirmId = useId();
  const submitGuardRef = useRef(false);

  const [token, setToken] = useState(() => searchParams.get("token") ?? "");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);

  const [fieldErrors, setFieldErrors] = useState<{
    token?: string;
    newPassword?: string;
    confirmPassword?: string;
  }>({});
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (submitGuardRef.current || submitting) return;

    const trimmedToken = token.trim();
    setToken(trimmedToken);
    setError(null);
    setMessage(null);

    const nextErrs: {
      token?: string;
      newPassword?: string;
      confirmPassword?: string;
    } = {};

    if (!trimmedToken) {
      nextErrs.token = "Reset token is required.";
    }
    const pwdErr = validateStrongPassword(newPassword);
    if (pwdErr) {
      nextErrs.newPassword = pwdErr;
    }
    if (!confirmPassword) {
      nextErrs.confirmPassword = "Confirm password is required.";
    } else if (confirmPassword !== newPassword) {
      nextErrs.confirmPassword = "Passwords do not match.";
    }

    setFieldErrors(nextErrs);
    if (Object.keys(nextErrs).length > 0) {
      return;
    }

    submitGuardRef.current = true;
    setSubmitting(true);
    try {
      const res = await authApi.resetPassword(trimmedToken, newPassword);
      setMessage(res.message);
      setToken("");
      setNewPassword("");
      setConfirmPassword("");
      setFieldErrors({});
      showToast({
        variant: "success",
        title: "Password updated",
        message: "You can now sign in with your new password.",
      });
    } catch (err) {
      const msg =
        err instanceof ApiClientError
          ? err.message
          : err instanceof Error && err.message
            ? err.message
            : "Reset failed.";
      if (err instanceof ApiClientError && err.fieldErrors) {
        setFieldErrors(err.fieldErrors);
      }
      setError(msg);
      showToast({
        variant: "error",
        title: "Reset failed",
        message: msg,
      });
    } finally {
      submitGuardRef.current = false;
      setSubmitting(false);
    }
  };

  return (
    <PublicLayout>
      <div className="auth-container">
        <Card
          title="Reset Password"
          subtitle="Enter the 15-minute reset token and choose a strong new password."
        >
          <form onSubmit={handleSubmit} className="form-stack" noValidate>
            {message && (
              <div className="ui-alert ui-alert-success" role="status">
                {message}
              </div>
            )}
            {error && <ErrorState message={error} />}

            <TextInput
              label="Reset Token"
              required
              value={token}
              error={fieldErrors.token}
              placeholder="Paste reset token"
              onChange={(e) => {
                setToken(e.target.value);
                setError(null);
                if (fieldErrors.token && e.target.value.trim()) {
                  setFieldErrors((p) => ({ ...p, token: undefined }));
                }
              }}
            />

            <FormField
              label="New Password"
              htmlFor={passwordId}
              required
              hint="Min 8 chars with uppercase, lowercase, number, and special character"
              error={fieldErrors.newPassword}
            >
              <div className="password-input-wrap">
                <input
                  id={passwordId}
                  type={showPassword ? "text" : "password"}
                  required
                  minLength={8}
                  autoComplete="new-password"
                  aria-invalid={Boolean(fieldErrors.newPassword)}
                  className="ui-input"
                  value={newPassword}
                  onChange={(e) => {
                    const val = e.target.value;
                    setNewPassword(val);
                    setError(null);
                    setFieldErrors((p) => ({
                      ...p,
                      newPassword: p.newPassword
                        ? validateStrongPassword(val)
                        : undefined,
                      confirmPassword:
                        confirmPassword && val !== confirmPassword
                          ? "Passwords do not match."
                          : undefined,
                    }));
                  }}
                />
                <button
                  type="button"
                  className="password-toggle-btn"
                  aria-label={showPassword ? "Hide password" : "Show password"}
                  onClick={() => setShowPassword((prev) => !prev)}
                >
                  {showPassword ? "Hide" : "Show"}
                </button>
              </div>
            </FormField>

            <FormField
              label="Confirm New Password"
              htmlFor={confirmId}
              required
              error={fieldErrors.confirmPassword}
            >
              <div className="password-input-wrap">
                <input
                  id={confirmId}
                  type={showConfirm ? "text" : "password"}
                  required
                  autoComplete="new-password"
                  aria-invalid={Boolean(fieldErrors.confirmPassword)}
                  className="ui-input"
                  value={confirmPassword}
                  onChange={(e) => {
                    const val = e.target.value;
                    setConfirmPassword(val);
                    setError(null);
                    setFieldErrors((p) => ({
                      ...p,
                      confirmPassword:
                        val && val !== newPassword
                          ? "Passwords do not match."
                          : undefined,
                    }));
                  }}
                />
                <button
                  type="button"
                  className="password-toggle-btn"
                  aria-label={
                    showConfirm
                      ? "Hide confirm password"
                      : "Show confirm password"
                  }
                  onClick={() => setShowConfirm((prev) => !prev)}
                >
                  {showConfirm ? "Hide" : "Show"}
                </button>
              </div>
            </FormField>

            <Button type="submit" loading={submitting} disabled={submitting}>
              {submitting ? "Updating Password..." : "Update Password"}
            </Button>
          </form>

          <div className="auth-links">
            <Link to="/forgot-password">Request a new token</Link>
            <Link to="/login">Go to Sign In</Link>
          </div>
        </Card>
      </div>
    </PublicLayout>
  );
}
