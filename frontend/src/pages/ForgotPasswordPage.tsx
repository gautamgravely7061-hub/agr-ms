import { useRef, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { authApi } from "../api/authApi";
import { ApiClientError } from "../api/client";
import { Button, Card, ErrorState, TextInput } from "../components/ui";
import { useToast } from "../context/ToastContext";
import { PublicLayout } from "../layouts/PublicLayout";

const EMAIL_REGEX = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;

export function ForgotPasswordPage() {
  const { showToast } = useToast();
  const submitGuardRef = useRef(false);

  const [email, setEmail] = useState("");
  const [emailError, setEmailError] = useState<string | undefined>(undefined);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const validateEmail = (raw: string): string | undefined => {
    const trimmed = raw.trim();
    if (!trimmed) return "Email address is required.";
    if (!EMAIL_REGEX.test(trimmed)) return "Enter a valid email address.";
    return undefined;
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (submitGuardRef.current || submitting) return;

    const trimmedEmail = email.trim().toLowerCase();
    setEmail(trimmedEmail);
    setError(null);
    setMessage(null);

    const validationErr = validateEmail(trimmedEmail);
    if (validationErr) {
      setEmailError(validationErr);
      return;
    }

    submitGuardRef.current = true;
    setSubmitting(true);
    try {
      const res = await authApi.forgotPassword(trimmedEmail);
      const successMsg =
        res.message ||
        "Reset token generated successfully. Check the backend console in development mode.";
      setMessage(successMsg);
      showToast({
        variant: "success",
        title: "Reset request processed",
        message: successMsg,
      });
    } catch (err) {
      const msg =
        err instanceof ApiClientError
          ? err.message
          : err instanceof Error && err.message
            ? err.message
            : "Unable to process password reset request.";
      if (err instanceof ApiClientError && err.fieldErrors?.email) {
        setEmailError(err.fieldErrors.email);
      }
      setError(msg);
      showToast({
        variant: "error",
        title: "Reset request failed",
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
          title="Forgot Password"
          subtitle="Enter your registered email address. In local development mode, reset tokens are logged only in the Spring Boot console under [DEV MAIL MODE]."
        >
          <form onSubmit={handleSubmit} className="form-stack" noValidate>
            {message && (
              <div className="ui-alert ui-alert-success" role="status">
                {message}
              </div>
            )}
            {error && <ErrorState message={error} />}

            <TextInput
              label="Account Email"
              type="email"
              required
              autoComplete="email"
              value={email}
              error={emailError}
              placeholder="farmer@example.com"
              onChange={(e) => {
                setEmail(e.target.value);
                setError(null);
                if (emailError) setEmailError(validateEmail(e.target.value));
              }}
              onBlur={() => {
                const trimmed = email.trim();
                setEmail(trimmed);
                setEmailError(validateEmail(trimmed));
              }}
            />

            <Button type="submit" loading={submitting} disabled={submitting}>
              {submitting ? "Requesting Token..." : "Request Reset Token"}
            </Button>
          </form>

          <div className="auth-links">
            <Link to="/reset-password">Already have a reset token?</Link>
            <Link to="/login">Back to Sign In</Link>
          </div>
        </Card>
      </div>
    </PublicLayout>
  );
}
