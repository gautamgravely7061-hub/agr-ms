# Agriculture Management System with Climate Change & AI-Based Recommendation System

An end-to-end, responsive three-tier web platform empowering **farmers** and **agricultural administrators** with structured crop lifecycle tracking, soil health analytics, live weather/climate alerts, scheduled farming reminders, and transparent ML/rules-based recommendations.

---

## Architecture Overview

```mermaid
flowchart LR
    U["Farmer / Admin Browser (Mobile, Tablet & Desktop)"] -->|"HTTPS / JSON"| FE["React + Vite + TypeScript (:5173)"]
    FE -->|"REST API + JWT Bearer"| BE["Spring Boot 3.5.0 API (:8080)"]
    BE -->|"JDBC / JPA + Flyway (V1-V4)"| DB[("MySQL 8.0 (:3306)")]
    BE -->|"Typed HTTP + Circuit Breaker"| ML["Python FastAPI ML Service (:8000)"]
    BE -->|"Cached HTTPS (TTL + Fallback)"| WX["Open-Meteo Weather API"]
    BE -->|"Magic-Byte Validated I/O"| FS["Local Disk Storage (/uploads/crops)"]
```

---

## Repository Structure

```text
agr-ms/
├── frontend/      # React 19 + Vite 6 + TypeScript SPA (:5173)
├── backend/       # Java Spring Boot 3.5.0 REST API (:8080)
├── ml-service/    # Python FastAPI + scikit-learn ML microservice (:8000)
├── database/      # Reference copies of Flyway SQL migrations & safe demo seeds
├── docs/          # Architecture, DB schema, API reference, setup, deployment, QA & Postman
├── scripts/       # Windows PowerShell environment check script
├── .env.example   # Root environment template (no real secrets)
└── .gitignore
```

---

## Implemented Modules

1. **Authentication & Security:** Farmer registration, Farmer/Admin portals, BCrypt(10) passwords, stateless JWT access tokens + revocable SHA-256 refresh tokens, dev-mode password recovery, auth rate limiting, CORS allowlist, and role/ownership checks.
2. **Farmer Profile & Dashboard:** Live DB-calculated KPIs (`totalPlots`, `totalCrops`, `activeCrops`, `unreadNotifications`), weather snapshot, latest soil status, recent AI recommendation, and Farm Plot CRUD.
3. **Crop Lifecycle Management:** Crop CRUD, search/status/plot filters, pagination, date validation, fertilizer application logs, irrigation schedules, and chronological cultivation timeline.
4. **Soil Management:** Plot soil profiles, historical `LAB`/`MANUAL`/`SENSOR` readings (`pH`, `N`, `P`, `K`, `moisture`), `null` vs `0` preservation, trend deltas, and Admin-managed reference benchmarks.
5. **Crop Monitoring & Secure Photos:** Growth/health/disease/pest logs, searchable informational knowledge base, and private field image uploads (`.jpg/.png/.webp`, `<= 5 MB`, magic-byte verification, randomized UUID storage outside DB).
6. **Weather & Climate:** Open-Meteo integration via `WeatherProvider`, TTL caching in MySQL, outage fallback, configurable Heavy Rain / Dry Spell / Heatwave alerts, and separate Forecast vs. Historical Snapshot archive.
7. **AI Recommendation Engine:** Python FastAPI service (`POST /predict/crop`, `/recommend/fertilizer`, `/recommend/irrigation`) with reproducible `scikit-learn` training script + labeled rules-based fallback, integrated with Spring Boot timeouts, retry, circuit breaker, and auditable history.
8. **Admin Governance:** Farmer directory search/filter, verify/suspend/reactivate/edit/remove with confirmation, Master Crop Catalog, Soil Benchmarks, Disease/Pest KB, AI audit inspector, and system audit logs.
9. **Reports & In-App Notifications:** Date/plot/status-filtered crop reports, formula-safe CSV export, print-friendly PDF view, and UTC timezone-safe idempotent scheduled reminders.

---

## Quick Start Order (Windows PowerShell, No Docker)

See [docs/local-setup.md](docs/local-setup.md) for full prerequisite and `.env` details.

1. **MySQL (`:3306`):** Ensure Windows service `MySQL80` is running (`CREATE DATABASE IF NOT EXISTS agr_ms;`).
2. **ML Service (`:8000`):**
   ```powershell
   cd ml-service
   Copy-Item .env.example .env
   py -3.12 -m venv .venv
   .\.venv\Scripts\Activate.ps1
   pip install -r requirements.txt
   uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
   ```
3. **Spring Boot Backend (`:8080`):**
   ```powershell
   cd backend
   Copy-Item .env.example .env   # Fill DB_PASSWORD, 32+ char JWT_SECRET, optional BOOTSTRAP_ADMIN_*
   .\mvnw.cmd spring-boot:run
   ```
4. **React Frontend (`:5173`):**
   ```powershell
   cd frontend
   Copy-Item .env.example .env
   npm.cmd install
   npm.cmd run dev
   ```

---

## Documentation Index
- [Windows Local Setup Guide](docs/local-setup.md)
- [Production Deployment Guide](docs/deployment.md)
- [System Architecture](docs/architecture.md)
- [Database Schema & ER Diagram](docs/database-schema.md)
- [Complete REST & ML API Reference](docs/api-overview.md)
- [Authentication & Security Design](docs/auth-security.md)
- [Weather Integration (Open-Meteo)](docs/weather-integration.md)
- [Python ML Provenance & Contract](docs/ml-service.md)
- [QA & Security Audit Report](docs/qa-security-audit.md)
- [Test Evidence, Known Limitations & Future Scope](docs/test-evidence-and-limitations.md)
- [Postman Collection](docs/postman/agr-ms-complete.postman_collection.json) & [Local Environment](docs/postman/agr-ms-local.postman_environment.json)
