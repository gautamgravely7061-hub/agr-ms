# Authentication & Authorization Architecture

## Token Strategy & Trade-Offs
This application uses **short-lived stateless JWT access tokens (15 min default)** paired with **database-backed revocable refresh tokens (7 days default)** stored as SHA-256 hashes in `refresh_tokens`.

- **Why this over pure stateless JWT alone:** Pure JWTs cannot be revoked on logout, password reset, or admin suspension until expiry. Storing hashed refresh tokens in MySQL limits exposure to the short access-token window while enabling immediate logout and refresh rotation.
- **Why this over server-side HTTP sessions:** Cleanly supports SPA + Postman REST testing without CSRF token plumbing on cross-origin Vite dev ports (`:5173` → `:8080`).
- **Trade-off:** Refreshing and revoking tokens hits MySQL, and a stolen access token remains valid until its short expiry (unless checked against user status—`JwtAuthenticationFilter` also verifies `user.status == ACTIVE` on requests).

## Security Controls Implemented
1. **Password Hashing:** `BCryptPasswordEncoder(10)`. Passwords are never stored or returned in DTOs.
2. **Role & Ownership Enforcement:**
   - `/api/v1/admin/**` requires `ROLE_ADMIN` in both `SecurityConfig` and `@PreAuthorize("hasRole('ADMIN')")`.
   - `/api/v1/me/profile` derives `userId` strictly from `@AuthenticationPrincipal`, never from request payloads.
   - Farmer login (`/auth/login`) and Admin login (`/auth/admin/login`) enforce role matching and return the same generic `"Invalid email or password."` error on mismatch.
3. **Generic Recovery & Dev Mail Mode:**
   - `/auth/forgot-password` returns a generic response regardless of whether an email exists.
   - `DevLogMailService` (`MAIL_MODE=dev-log`) logs reset tokens clearly under `[DEV MAIL MODE]` instead of sending SMTP mail.
4. **Rate Limiting & CORS:**
   - `AuthRateLimitFilter` limits `/api/v1/auth/**` requests per client IP (`AUTH_RATE_LIMIT_MAX_REQUESTS` / `AUTH_RATE_LIMIT_WINDOW_SECONDS`).
   - Strict CORS origin allowlist from `CORS_ALLOWED_ORIGINS`.
