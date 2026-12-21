# System Architecture

## Three-Tier Component Overview

```mermaid
flowchart LR
    U["Farmer / Admin Browser"] -->|"HTTP / JSON"| FE["React + Vite + TypeScript (:5173)"]
    FE -->|"REST + JWT Bearer"| BE["Spring Boot 3.5.0 API (:8080)"]
    BE -->|"JDBC / JPA + Flyway (V1-V4)"| DB[("MySQL 8.0 (:3306)")]
    BE -->|"RestClient + Retry + Circuit Breaker"| ML["Python FastAPI ML Service (:8000)"]
    BE -->|"Cached HTTPS (20 min TTL)"| WX["Open-Meteo Weather API"]
    BE -->|"Validated File I/O"| FS["Local Storage (uploads/crops)"]
```

## Key Architectural Patterns
- **Strict Layer Boundaries:** React talks exclusively to Spring Boot (`/api/v1`). Spring Boot owns authentication, RBAC (`FARMER`/`ADMIN`), ownership validation, MySQL persistence, weather caching/alerts, ML orchestration, and local file storage.
- **Database Ownership:** Flyway manages all DDL (`V1`–`V4`) with `spring.jpa.hibernate.ddl-auto=validate`.
- **Resilience & Graceful Degradation:**
  - `OpenMeteoWeatherProvider` is abstracted behind `WeatherProvider` with 3s/5s timeouts and MySQL snapshot cache fallback (`UNAVAILABLE_USING_CACHE`).
  - `HttpMlServiceClient` enforces 3s/6s timeouts, single safe retry for read-only predictions, and a 30s cooldown circuit breaker with `backend-degraded-fallback-v1` persistence if the Python service is offline.
- **Background Scheduling:** `FarmingReminderScheduler` runs on UTC (`ZoneOffset.UTC`) using unique `dedupe_key` guards for idempotent in-app reminders.
