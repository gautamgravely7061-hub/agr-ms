# Project Report Outline & Viva Preparation Guide

Based strictly on the implemented system in `c:\clg_project\agr-ms`.

---

## 1. Concise Project Report Outline

1. **Chapter 1 — Introduction & Problem Statement**
   - Challenges in traditional farming (weather volatility, blind fertilizer dosing, fragmented recordkeeping).
   - Objectives: unified farmer/admin platform integrating crop lifecycle tracking, soil health analytics, Open-Meteo weather telemetry, and transparent AI/rules decision support.
2. **Chapter 2 — System Architecture & Technology Justification**
   - **React 19 + Vite + TypeScript:** Component-based responsive SPA; TypeScript prevents `null` vs `0` bugs in soil/weather DTOs.
   - **Java + Spring Boot 3.5.0 (compiled targeting Java 21):** Strong typing, Spring Security RBAC, JPA/Hibernate validation, Flyway migrations, and clean orchestration of Weather + ML microservices.
   - **MySQL 8.0 + Flyway (`V1`–`V4`):** Normalized 20-table relational schema with strict foreign keys, `CHECK` constraints, and versioned DDL.
   - **Python FastAPI + scikit-learn:** Lightweight ML microservice decoupled from Java so Python data-science libraries (`scikit-learn`, `pandas`, `joblib`) deploy independently.
   - **Open-Meteo Weather API:** Keyless student-prototype meteorological integration abstracted behind `WeatherProvider`.
3. **Chapter 3 — Database Design & ER Model**
   - Explain the 20 normalized tables (see [database-schema.md](database-schema.md)): Identity (`users`, `refresh_tokens`, `password_reset_tokens`, `audit_logs`), Farm & Soil (`farmer_profiles`, `farm_plots`, `soil_profiles`, `soil_readings`, `soil_reference_benchmarks`), Crops & Monitoring (`master_crops`, `crops`, `fertilizer_logs`, `irrigation_schedules`, `crop_monitoring_logs`, `crop_images`, `disease_pest_reference`), Weather/AI/Alerts (`weather_snapshots`, `weather_alerts`, `recommendations`, `notifications`).
4. **Chapter 4 — Implemented Modules vs. Future Scope**
   - **Implemented:** Auth/RBAC (`FARMER`/`ADMIN`), Dashboard, Plots, Crops/Fertilizer/Irrigation + Timeline, Soil Profiles/Readings/Trends, Manual Monitoring + KB + Secure Disk Images, Open-Meteo + Caching + Alerts, FastAPI Crop/Fertilizer/Irrigation + Spring Circuit Breaker + Audit History, Admin Governance, Reports + CSV + UTC Scheduled In-App Reminders.
   - **Explicitly Future Scope (Not Implemented):** Automated CV plant disease recognition from photos, external SMTP email delivery, external FCM/APNs push notifications, IoT hardware webhook ingestion, server-side binary PDF generation.
5. **Chapter 5 — Security Design**
   - BCrypt(10), JWT + revocable SHA-256 refresh tokens, backend ownership checks, rate limiting on `/auth/**`, CORS allowlist, magic-byte file upload validation, CSV formula escaping, sanitized DB errors.
6. **Chapter 6 — Testing & Verification Results**
   - **Backend:** `24/24` JUnit/MockMvc integration & audit tests passed (`.\mvnw.cmd test`).
   - **Frontend:** `tsc --noEmit` & `vite build` (`83` modules) passed; `npm audit` `0` vulnerabilities.
   - **Python ML:** `pytest` suite written (`test_health.py`, `test_crop_prediction.py`, `test_advisory_endpoints.py`); pending Python 3.12 installation on the local Windows host.
7. **Chapter 7 — Limitations & Conclusion**

---

## 2. Likely Viva Questions & Technically Accurate Answers

1. **Why did you separate the Python ML service from the Spring Boot backend instead of putting everything in one app?**
   - Spring Boot excels at enterprise REST APIs, JWT security, transactions, and MySQL persistence, while Python excels at `scikit-learn`/`pandas` ML pipelines. Decoupling them over HTTP lets each scale independently and allows Spring Boot's circuit breaker/fallback to keep the farm dashboard working even if the ML service goes offline.
2. **How do you handle authentication and logout if JWTs are stateless?**
   - Access tokens are short-lived stateless JWTs (15 min), paired with opaque refresh tokens stored as SHA-256 hashes in MySQL (`refresh_tokens`). On logout, password reset, or admin suspension, the refresh token is revoked in MySQL, and `JwtAuthenticationFilter` also checks `user.status == ACTIVE`.
3. **Why did you use Flyway with `spring.jpa.hibernate.ddl-auto=validate` instead of `ddl-auto=update`?**
   - `ddl-auto=update` can leave unpredictable schema drift in production and doesn't track versioned seed data or constraints cleanly. Flyway (`V1`–`V4`) makes every schema change repeatable and auditable, while Hibernate `validate` verifies at startup that every `@Entity` matches MySQL exactly.
4. **How do you prevent one farmer from viewing or deleting another farmer's crops, plots, or images?**
   - Every service query resolves ownership from `@AuthenticationPrincipal` (`principal.getUserId()`), e.g., `findByIdAndFarmerUserId(id, userId)` — never trusting a `farmerId` from the request body. Frontend route guards are only for UX.
5. **How do you secure crop image uploads, and why aren't images stored as BLOBs in MySQL?**
   - Storing images on disk (`FILE_UPLOAD_DIR`) keeps MySQL lean and fast; MySQL stores only metadata (`crop_images`). `ImageStorageService` validates extension, MIME type, **magic bytes** (JPEG/PNG/WEBP headers), `<= 5 MB` size, generates UUID filenames, prevents path traversal, and serves files only via authenticated `GET /api/v1/images/{id}` with `X-Content-Type-Options: nosniff`.
6. **Why does your soil module distinguish `null` from `0`?**
   - If a lab test only measured pH and Nitrogen, Phosphorus and Potassium were *not measured* (`null`), not `0 kg/ha`. Treating missing values as `0` would trigger false fertilizer deficiency recommendations and skewed trend deltas.
7. **What happens if the Open-Meteo Weather API or the Python ML service goes down?**
   - `WeatherService` catches `WeatherProviderUnavailableException` (3s/5s timeout, HTTP 429/5xx) and falls back to the latest cached snapshot in `weather_snapshots` (`UNAVAILABLE_USING_CACHE`). `HttpMlServiceClient` uses timeouts, 1 safe retry, and a 30s circuit breaker, falling back to `backend-degraded-fallback-v1` so the UI never crashes.
8. **What happens if the Python ML service does not have a trained dataset model loaded?**
   - It activates `rules-crop-fallback-v1` (`is_fallback = true`) and sets `score = null` (`score_type = "rules_rank_only"`), explicitly warning the user rather than fabricating ML probabilities. Once a public CSV (`N,P,K,temperature,humidity,ph,rainfall,label`) is trained via `app/train.py`, `crop_model.joblib` and `model_metadata.json` enable real `RandomForestClassifier` predictions.
9. **Does your app perform automated image-based disease detection?**
   - No — we deliberately did not fake computer-vision diagnosis without a validated plant-pathology dataset. Step 08 provides manual field observation logging, private photo archiving, and a searchable Disease & Pest Reference Knowledge Base.
10. **How does your reminder scheduler avoid sending duplicate notifications?**
    - `FarmingReminderScheduler` runs in UTC (`ZoneOffset.UTC`) and assigns a deterministic `dedupe_key` per event (e.g., `rem-irrig-<scheduleId>-<date>`), checked via `existsByDedupeKey` and enforced by a `UNIQUE` index on `notifications.dedupe_key`.
11. **Why is CSRF disabled in `SecurityConfig`?**
    - Spring Security CSRF protection is needed for cookie-based browser sessions. Our API is stateless and authenticates via the `Authorization: Bearer <JWT>` header, which browsers do not attach automatically on cross-site requests.
12. **How did you run Spring Boot 3.5.0 on JDK 27 locally?**
    - `backend/pom.xml` configures `<maven.compiler.release>21</maven.compiler.release>` so `javac` emits Java 21 LTS bytecode, ensuring compatibility with Spring Framework's ASM classpath scanner and ByteBuddy while running on the installed JDK.
