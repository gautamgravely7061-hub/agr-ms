# Test Evidence Checklist, Known Limitations & Future Enhancements

## 1. Executed Test & Build Evidence (Observed in Session)

| Layer | Command | Result | Scope & Notes |
|---|---|---|---|
| **Backend (Spring Boot 3.5.0)** | `cd backend; .\mvnw.cmd test` | **PASS** (`Tests run: 24, Failures: 0, Errors: 0, Skipped: 0`) | Executed against H2 (`MODE=MySQL`) with Flyway `V1`–`V4` + Hibernate `ddl-auto=validate`; `@MockitoBean` used for external `WeatherProvider` & `MlServiceClient`. |
| **Frontend Lint** | `cd frontend; npm.cmd run lint` | **PASS** (`0` errors) | Strict TypeScript (`tsc --noEmit`). |
| **Frontend Build** | `cd frontend; npm.cmd run build` | **PASS** (`83` modules, `1.44s`) | Production Vite bundle (`frontend/dist/`). |
| **Frontend Deps** | `cd frontend; npm.cmd audit` | **PASS** (`found 0 vulnerabilities`) | Audited `74` packages. |
| **Static Security Scans** | PowerShell `Select-String` | **PASS** (`0` unsafe hits) | Checked for `dangerouslySetInnerHTML`, `innerHTML`, `eval(`, `createNativeQuery`, `Statement`, `DriverManager`. |
| **Python ML Service** | `cd ml-service; pytest` | **Not executed here** | Python 3.12 is not yet installed on this host (`py` not found). Unit tests (`test_health.py`, `test_crop_prediction.py`, `test_advisory_endpoints.py`) are ready to run once Python 3.12 is installed. |
| **Live MySQL Boot** | `cd backend; .\mvnw.cmd spring-boot:run` | **Pending local `.env`** | Local `MySQL80` (`8.0.46`) is running on `:3306`; requires user's `DB_PASSWORD` & `JWT_SECRET` in `backend/.env`. |

### Backend Test Suite Breakdown (9 Test Classes / 24 Tests)
1. `HealthControllerTest` — Public `/api/v1/health` check.
2. `SchemaMigrationTest` — Flyway `V1`–`V4` + Hibernate `ddl-auto=validate` + seed counts.
3. `AuthAndAuthorizationIntegrationTest` — Farmer register, BCrypt, login, portal isolation, profile GET/PUT, token refresh/logout, forgot/reset password, rate limiting (`429`).
4. `FarmerDashboardAndPlotIntegrationTest` — Empty vs DB-calculated dashboard counts, plot CRUD & ownership, `409` delete protection.
5. `CropLifecycleIntegrationTest` — Crop CRUD, search/filter/pagination, date validation, cross-farmer isolation, fertilizer/irrigation logs & timeline.
6. `SoilManagementIntegrationTest` — Soil profiles, NPK/pH range validation, `0` vs `null` trend preservation, admin soil benchmarks (`403` for farmer).
7. `MonitoringAndImageSecurityIntegrationTest` — Monitoring logs, reference KB search, valid PNG magic-byte upload, rejection of spoofed/HTML/oversized (`> 5 MB`) files, `nosniff`, private access control.
8. `WeatherModuleIntegrationTest` — Missing coordinates, live fetch + TTL caching, `HEAVY_RAIN` & `DROUGHT` alerts, outage cache fallback, alert acknowledgement ownership.
9. `RecommendationIntegrationTest` — Crop/Fertilizer/Irrigation persistence, invalid input rejection, ML timeout/outage degraded fallback, circuit breaker opening.
10. `AdminGovernanceIntegrationTest` — `403` across all admin endpoints for farmers, secret-free farmer list, suspension revoking refresh tokens, catalog CRUD, audit logs, safe deletion.
11. `ReportsAndNotificationsIntegrationTest` — Date/status crop report filtering, formula-safe CSV export, scheduler idempotency (`0` duplicates on rerun), read/unread & isolation.
12. `SecurityAndResilienceAuditTest` — Expired JWT (`401`), malformed JSON (`400`), security headers, CORS allow/deny, sanitized DB error (`503`), `X-Forwarded-For` rate-limit hardening.

---

## 2. Known Limitations
1. **Password Reset Email (`MAIL_MODE=dev-log`):** Locally logs reset tokens to the Spring Boot console instead of sending real SMTP emails.
2. **Notifications:** In-app notifications and UTC-scheduled reminders only; external web/mobile push providers (FCM/APNs) are not configured.
3. **Crop Image Uploads:** Stored locally on disk (`FILE_UPLOAD_DIR`) without automated computer-vision disease diagnosis; disease/pest tracking is manual observation + informational KB.
4. **ML Baseline & Advisory Rules:** Crop prediction defaults to a clearly labeled rules-based fallback until a public crop CSV is supplied to `python -m app.train`; fertilizer/irrigation endpoints use deterministic agronomic rules rather than certified lab prescriptions.
5. **Report Export:** Supports CSV download plus browser print-to-PDF (`window.print()`); server-side binary PDF rendering is not included.

---

## 3. Future Enhancements
- Integrate an SMTP provider (e.g., SendGrid/SES) for production password resets and email digests.
- Add object storage (S3/MinIO) for horizontal multi-instance crop image scaling.
- Train and evaluate a validated plant-pathology vision model if an annotated crop-disease image dataset is added.
- Add multi-language localization (`i18n`) using `farmer_profiles.primary_language`.
- Integrate IoT soil-moisture sensor ingestion webhooks (`source=SENSOR`).
