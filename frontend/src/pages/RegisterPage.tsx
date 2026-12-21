import { useId, useRef, useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { authApi } from "../api/authApi";
import { ApiClientError } from "../api/client";
import {
  Button,
  Card,
  ErrorState,
  FormField,
  StatusBadge,
  TextInput,
} from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { PublicLayout } from "../layouts/PublicLayout";

type RegistrationField =
  | "fullName"
  | "email"
  | "phone"
  | "password"
  | "confirmPassword"
  | "addressLine"
  | "district"
  | "state";

const EMAIL_REGEX = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
const NAME_REGEX = /^[A-Za-z ]+$/;
const INDIAN_PHONE_REGEX = /^[6-9][0-9]{9}$/;

function validateFullName(value: string): string | undefined {
  const trimmed = value.trim();
  if (!trimmed) return "Full name is required.";
  if (!NAME_REGEX.test(trimmed)) {
    return "Full name must contain only alphabets and spaces.";
  }
  if (trimmed.length < 3) {
    return "Full name must be at least 3 characters.";
  }
  if (trimmed.length > 150) {
    return "Full name must not exceed 150 characters.";
  }
  return undefined;
}

function validateEmailFormat(value: string): string | undefined {
  const trimmed = value.trim();
  if (!trimmed) return "Email address is required.";
  if (!EMAIL_REGEX.test(trimmed)) {
    return "Enter a valid email address (e.g., farmer@example.com).";
  }
  if (trimmed.length > 190) {
    return "Email must not exceed 190 characters.";
  }
  return undefined;
}

function validatePhone(value: string): string | undefined {
  const trimmed = value.trim();
  if (!trimmed) return "Phone number is required.";
  if (!/^[0-9]+$/.test(trimmed)) {
    return "Phone number must contain only numeric digits.";
  }
  if (trimmed.length !== 10) {
    return "Phone number must be exactly 10 digits.";
  }
  if (!INDIAN_PHONE_REGEX.test(trimmed)) {
    return "Enter a valid 10-digit Indian mobile number starting with 6, 7, 8, or 9.";
  }
  return undefined;
}

function validatePassword(value: string): string | undefined {
  if (!value) return "Password is required.";
  if (value.length < 8) {
    return "Password must be at least 8 characters.";
  }
  const missing: string[] = [];
  if (!/[A-Z]/.test(value)) missing.push("an uppercase letter");
  if (!/[a-z]/.test(value)) missing.push("a lowercase letter");
  if (!/[0-9]/.test(value)) missing.push("a number");
  if (!/[^A-Za-z0-9\s]/.test(value)) missing.push("a special character");
  if (missing.length > 0) {
    return `Password must include ${missing.join(", ")}.`;
  }
  if (value.length > 100) {
    return "Password must not exceed 100 characters.";
  }
  return undefined;
}

function validateConfirmPassword(
  confirmValue: string,
  passwordValue: string
): string | undefined {
  if (!confirmValue) return "Confirm password is required.";
  if (confirmValue !== passwordValue) {
    return "Passwords do not match.";
  }
  return undefined;
}

function validateAddressLine(value: string): string | undefined {
  const trimmed = value.trim();
  if (!trimmed) return "Address is required.";
  if (trimmed.length < 5) {
    return "Address must be at least 5 characters.";
  }
  if (trimmed.length > 255) {
    return "Address must not exceed 255 characters.";
  }
  return undefined;
}

export function RegisterPage() {
  const { setAuthSession } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const passwordInputId = useId();
  const confirmPasswordInputId = useId();
  const submitGuardRef = useRef(false);
  const emailCheckSeqRef = useRef(0);
  const phoneCheckSeqRef = useRef(0);

  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [addressLine, setAddressLine] = useState("");
  const [district, setDistrict] = useState("");
  const [stateName, setStateName] = useState("");

  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);

  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<
    Partial<Record<RegistrationField, string>>
  >({});
  const [duplicateEmailError, setDuplicateEmailError] = useState<string | null>(
    null
  );
  const [duplicatePhoneError, setDuplicatePhoneError] = useState<string | null>(
    null
  );
  const [checkingEmail, setCheckingEmail] = useState(false);
  const [checkingPhone, setCheckingPhone] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const setSingleFieldError = (
    field: RegistrationField,
    message: string | undefined
  ) => {
    setFieldErrors((prev) => {
      if (!message) {
        if (!(field in prev)) return prev;
        const next = { ...prev };
        delete next[field];
        return next;
      }
      return { ...prev, [field]: message };
    });
  };

  const handleFullNameChange = (value: string) => {
    setFullName(value);
    setError(null);
    if (fieldErrors.fullName) {
      setSingleFieldError("fullName", validateFullName(value));
    }
  };

  const handleEmailChange = (value: string) => {
    setEmail(value);
    setError(null);
    setDuplicateEmailError(null);
    if (fieldErrors.email) {
      setSingleFieldError("email", validateEmailFormat(value));
    }
  };

  const handleEmailBlur = async () => {
    const trimmed = email.trim();
    if (trimmed !== email) {
      setEmail(trimmed);
    }
    const formatErr = validateEmailFormat(trimmed);
    if (formatErr) {
      setSingleFieldError("email", formatErr);
      return;
    }

    const seq = ++emailCheckSeqRef.current;
    setCheckingEmail(true);
    try {
      const result = await authApi.checkAvailability({ email: trimmed });
      if (seq !== emailCheckSeqRef.current) return;
      if (result.emailRegistered) {
        const msg = "An account with this email is already registered.";
        setDuplicateEmailError(msg);
        setSingleFieldError("email", msg);
      } else {
        setDuplicateEmailError(null);
        setSingleFieldError("email", undefined);
      }
    } catch {
      // Final duplicate check still enforced server-side on submit
    } finally {
      if (seq === emailCheckSeqRef.current) {
        setCheckingEmail(false);
      }
    }
  };

  const handlePhoneChange = (rawValue: string) => {
    const digitsOnly = rawValue.replace(/\D/g, "").slice(0, 10);
    const hadInvalidInput = /[^0-9]/.test(rawValue) || rawValue.replace(/\D/g, "").length > 10;

    setPhone(digitsOnly);
    setError(null);
    setDuplicatePhoneError(null);

    if (hadInvalidInput) {
      setSingleFieldError(
        "phone",
        "Only 10 numeric digits (0-9) are allowed for Indian mobile numbers."
      );
      return;
    }

    if (fieldErrors.phone) {
      setSingleFieldError("phone", validatePhone(digitsOnly));
    }
  };

  const handlePhoneBlur = async () => {
    const formatErr = validatePhone(phone);
    if (formatErr) {
      setSingleFieldError("phone", formatErr);
      return;
    }

    const seq = ++phoneCheckSeqRef.current;
    setCheckingPhone(true);
    try {
      const result = await authApi.checkAvailability({ phone });
      if (seq !== phoneCheckSeqRef.current) return;
      if (result.phoneRegistered) {
        const msg = "An account with this phone number is already registered.";
        setDuplicatePhoneError(msg);
        setSingleFieldError("phone", msg);
      } else {
        setDuplicatePhoneError(null);
        setSingleFieldError("phone", undefined);
      }
    } catch {
      // Final duplicate check still enforced server-side on submit
    } finally {
      if (seq === phoneCheckSeqRef.current) {
        setCheckingPhone(false);
      }
    }
  };

  const handlePasswordChange = (value: string) => {
    setPassword(value);
    setError(null);
    if (fieldErrors.password) {
      setSingleFieldError("password", validatePassword(value));
    }
    if (confirmPassword || fieldErrors.confirmPassword) {
      setSingleFieldError(
        "confirmPassword",
        validateConfirmPassword(confirmPassword, value)
      );
    }
  };

  const handleConfirmPasswordChange = (value: string) => {
    setConfirmPassword(value);
    setError(null);
    if (fieldErrors.confirmPassword || value.length > 0) {
      setSingleFieldError(
        "confirmPassword",
        validateConfirmPassword(value, password)
      );
    }
  };

  const handleAddressChange = (value: string) => {
    setAddressLine(value);
    setError(null);
    if (fieldErrors.addressLine) {
      setSingleFieldError("addressLine", validateAddressLine(value));
    }
  };

  const validateAllFields = (): boolean => {
    const nextErrors: Partial<Record<RegistrationField, string>> = {};

    const nameErr = validateFullName(fullName);
    if (nameErr) nextErrors.fullName = nameErr;

    const emailErr = validateEmailFormat(email) ?? duplicateEmailError ?? undefined;
    if (emailErr) nextErrors.email = emailErr;

    const phoneErr = validatePhone(phone) ?? duplicatePhoneError ?? undefined;
    if (phoneErr) nextErrors.phone = phoneErr;

    const passwordErr = validatePassword(password);
    if (passwordErr) nextErrors.password = passwordErr;

    const confirmErr = validateConfirmPassword(confirmPassword, password);
    if (confirmErr) nextErrors.confirmPassword = confirmErr;

    const addrErr = validateAddressLine(addressLine);
    if (addrErr) nextErrors.addressLine = addrErr;

    setFieldErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (submitGuardRef.current || submitting) {
      return;
    }

    const trimmedName = fullName.trim();
    const trimmedEmail = email.trim().toLowerCase();
    const trimmedPhone = phone.trim();
    const trimmedAddress = addressLine.trim();
    const trimmedDistrict = district.trim();
    const trimmedState = stateName.trim();

    setFullName(trimmedName);
    setEmail(trimmedEmail);
    setAddressLine(trimmedAddress);
    setDistrict(trimmedDistrict);
    setStateName(trimmedState);
    setError(null);

    if (!validateAllFields()) {
      const msg = "Please correct the highlighted registration fields.";
      setError(msg);
      showToast({
        variant: "error",
        title: "Validation failed",
        message: msg,
      });
      return;
    }

    submitGuardRef.current = true;
    setSubmitting(true);
    try {
      try {
        const availability = await authApi.checkAvailability({
          email: trimmedEmail,
          phone: trimmedPhone,
        });
        const dupErrors: Partial<Record<RegistrationField, string>> = {};
        if (availability.emailRegistered) {
          const msg = "An account with this email is already registered.";
          setDuplicateEmailError(msg);
          dupErrors.email = msg;
        }
        if (availability.phoneRegistered) {
          const msg = "An account with this phone number is already registered.";
          setDuplicatePhoneError(msg);
          dupErrors.phone = msg;
        }
        if (Object.keys(dupErrors).length > 0) {
          setFieldErrors((prev) => ({ ...prev, ...dupErrors }));
          const msg =
            dupErrors.email ??
            dupErrors.phone ??
            "Email or phone number is already registered.";
          setError(msg);
          showToast({
            variant: "error",
            title: "Duplicate account details",
            message: msg,
          });
          return;
        }
      } catch {
        // Proceed to server POST /auth/register which authoritatively rejects duplicates
      }

      const response = await authApi.registerFarmer({
        fullName: trimmedName,
        email: trimmedEmail,
        password,
        confirmPassword,
        phone: trimmedPhone,
        addressLine: trimmedAddress,
        district: trimmedDistrict || undefined,
        state: trimmedState || undefined,
      });
      setAuthSession(response);
      showToast({
        variant: "success",
        title: "Account created",
        message: "Welcome to your farmer workspace.",
      });
      navigate("/farmer/dashboard");
    } catch (err) {
      if (err instanceof ApiClientError) {
        setError(err.message);
        if (err.fieldErrors) {
          setFieldErrors(
            err.fieldErrors as Partial<Record<RegistrationField, string>>
          );
        }
        showToast({
          variant: "error",
          title: "Registration failed",
          message: err.message,
        });
      } else {
        const fallbackMsg = "Registration failed. Please try again.";
        setError(fallbackMsg);
        showToast({
          variant: "error",
          title: "Registration failed",
          message: fallbackMsg,
        });
      }
    } finally {
      submitGuardRef.current = false;
      setSubmitting(false);
    }
  };

  return (
    <PublicLayout>
      <div className="auth-container">
        <Card
          title="Create Farmer Account"
          subtitle="Register to manage plots, crops, soil health, and climate alerts."
          action={<StatusBadge tone="primary">FARMER</StatusBadge>}
        >
          <form onSubmit={handleSubmit} className="form-stack" noValidate>
            {error && <ErrorState message={error} />}

            <TextInput
              label="Full Name"
              required
              value={fullName}
              error={fieldErrors.fullName}
              hint="Alphabets and spaces only (minimum 3 characters)"
              onChange={(e) => handleFullNameChange(e.target.value)}
              onBlur={() => {
                const trimmed = fullName.trim();
                setFullName(trimmed);
                setSingleFieldError("fullName", validateFullName(trimmed));
              }}
              placeholder="e.g., Ramesh Kulkarni"
            />

            <TextInput
              label="Email Address"
              type="email"
              required
              autoComplete="email"
              value={email}
              error={fieldErrors.email}
              hint={
                checkingEmail
                  ? "Checking email availability..."
                  : "Used to sign in to your farmer account"
              }
              onChange={(e) => handleEmailChange(e.target.value)}
              onBlur={() => void handleEmailBlur()}
              placeholder="farmer@example.com"
            />

            <TextInput
              label="Phone Number"
              type="tel"
              inputMode="numeric"
              required
              maxLength={10}
              value={phone}
              error={fieldErrors.phone}
              hint={
                checkingPhone
                  ? "Checking phone availability..."
                  : "10-digit Indian mobile number (starts with 6-9)"
              }
              onChange={(e) => handlePhoneChange(e.target.value)}
              onBlur={() => void handlePhoneBlur()}
              placeholder="9876543210"
            />

            <FormField
              label="Password"
              htmlFor={passwordInputId}
              required
              hint="Min 8 chars with uppercase, lowercase, number, and special character"
              error={fieldErrors.password}
            >
              <div className="password-input-wrap">
                <input
                  id={passwordInputId}
                  type={showPassword ? "text" : "password"}
                  required
                  minLength={8}
                  autoComplete="new-password"
                  aria-invalid={Boolean(fieldErrors.password)}
                  aria-describedby={
                    fieldErrors.password
                      ? `${passwordInputId}-error`
                      : `${passwordInputId}-hint`
                  }
                  className="ui-input"
                  value={password}
                  onChange={(e) => handlePasswordChange(e.target.value)}
                  onBlur={() =>
                    setSingleFieldError("password", validatePassword(password))
                  }
                  placeholder="StrongPass#2026"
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
              label="Confirm Password"
              htmlFor={confirmPasswordInputId}
              required
              error={fieldErrors.confirmPassword}
            >
              <div className="password-input-wrap">
                <input
                  id={confirmPasswordInputId}
                  type={showConfirmPassword ? "text" : "password"}
                  required
                  autoComplete="new-password"
                  aria-invalid={Boolean(fieldErrors.confirmPassword)}
                  aria-describedby={
                    fieldErrors.confirmPassword
                      ? `${confirmPasswordInputId}-error`
                      : undefined
                  }
                  className="ui-input"
                  value={confirmPassword}
                  onChange={(e) => handleConfirmPasswordChange(e.target.value)}
                  onBlur={() =>
                    setSingleFieldError(
                      "confirmPassword",
                      validateConfirmPassword(confirmPassword, password)
                    )
                  }
                  placeholder="Re-enter password"
                />
                <button
                  type="button"
                  className="password-toggle-btn"
                  aria-label={
                    showConfirmPassword
                      ? "Hide confirm password"
                      : "Show confirm password"
                  }
                  onClick={() => setShowConfirmPassword((prev) => !prev)}
                >
                  {showConfirmPassword ? "Hide" : "Show"}
                </button>
              </div>
            </FormField>

            <TextInput
              label="Address"
              required
              value={addressLine}
              error={fieldErrors.addressLine}
              hint="Minimum 5 characters (house/plot, village, or street)"
              onChange={(e) => handleAddressChange(e.target.value)}
              onBlur={() => {
                const trimmed = addressLine.trim();
                setAddressLine(trimmed);
                setSingleFieldError("addressLine", validateAddressLine(trimmed));
              }}
              placeholder="e.g., Plot 12, Shastri Nagar"
            />

            <div className="form-grid">
              <TextInput
                label="District"
                value={district}
                error={fieldErrors.district}
                onChange={(e) => setDistrict(e.target.value)}
                onBlur={() => setDistrict((prev) => prev.trim())}
              />
              <TextInput
                label="State"
                value={stateName}
                error={fieldErrors.state}
                onChange={(e) => setStateName(e.target.value)}
                onBlur={() => setStateName((prev) => prev.trim())}
              />
            </div>

            <Button type="submit" loading={submitting} disabled={submitting}>
              {submitting ? "Creating Account..." : "Create Account"}
            </Button>
          </form>

          <div className="auth-links">
            <Link to="/login">Already registered? Sign In</Link>
          </div>
        </Card>
      </div>
    </PublicLayout>
  );
}
