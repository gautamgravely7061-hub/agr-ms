# End-to-End QA, Security & UX Audit Report (Step 15)

## Security & Vulnerability Checklist
| Area | Audit Verification | Status |
|---|---|---|
| **SQL Injection** | Zero string-concatenated SQL/JPQL queries; all Spring Data queries use named parameters (`:param`). | Verified |
| **XSS** | Zero `dangerouslySetInnerHTML`, `innerHTML`, or `eval(` sinks in `frontend/src`. CSV export escapes leading formula characters (`=`, `+`, `-`, `@`). | Verified |
| **CSRF & Auth** | Stateless Bearer JWT (`SessionCreationPolicy.STATELESS`); no auth cookies used. | Verified |
| **CORS** | Explicit `CORS_ALLOWED_ORIGINS` allowlist in `SecurityConfig` (`http://localhost:5173` default). Untrusted origins blocked. | Verified |
| **HTTP Security Headers** | Explicit `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, and `Referrer-Policy: strict-origin-when-cross-origin`. | Fixed & Verified |
| **Passwords & Secrets** | BCrypt(10); no secrets committed; `JWT_SECRET` & `DB_PASSWORD` via env; DTOs never serialize `passwordHash` or token hashes. | Verified |
| **File Upload Security** | `.jpg/.jpeg/.png/.webp`, `<= 5 MB`, MIME check, magic-byte validation, randomized UUID names, path-traversal guard, private `GET /images/{id}`. | Verified |
| **Rate Limiting** | `AuthRateLimitFilter` fixed-window limiter on `/api/v1/auth/**` hardened to ignore untrusted `X-Forwarded-For` by default (`trustForwardedFor=false`) and prune expired keys (`> 5000`). | Fixed & Verified |
| **Error & DB Sanitization** | `GlobalExceptionHandler` handles `DataAccessException` (`503`), malformed JSON (`400`), bad params (`400`), and unexpected errors (`500`) without leaking SQL or stack traces. | Fixed & Verified |
| **Frontend Auth Refresh & Print UX** | `apiFetchRaw` shares `401` refresh retry with image/CSV downloads; `@media print` hides navigation chrome when printing crop reports. | Fixed & Verified |
| **npm Dependencies** | `npm.cmd audit` reported `0` known vulnerabilities (`74` packages). | Verified |
