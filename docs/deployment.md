# Production Deployment Guide

## 1. Deployment Architecture

```mermaid
flowchart LR
    CDN["HTTPS Static Host / CDN (React dist/)"] -->|"HTTPS / JSON"| API["Spring Boot Container / JVM (:8080)"]
    API -->|"TLS JDBC"| DB[("Managed MySQL 8.0+")]
    API -->|"Private Network HTTP"| ML["Python FastAPI + Uvicorn (:8000)"]
    API -->|"HTTPS"| WX["Open-Meteo Weather API"]
    API -->|"Persistent Volume"| VOL[("Persistent Disk (/data/uploads/crops)")]
```

---

## 2. Hosting Options (No-Vendor Lock-In)
- **Frontend (`frontend/dist`):** Build with `npm run build` and deploy static assets to **Vercel**, **Netlify**, or **Cloudflare Pages**, setting `VITE_API_BASE_URL=https://api.your-domain.com/api/v1`.
- **Backend (`backend/target/*.jar`):** Build with `./mvnw package -DskipTests` and deploy to **Render**, **Railway**, **Fly.io**, or a Linux VPS behind Nginx/Caddy TLS termination.
- **ML Service (`ml-service/`):** Deploy as a private internal service running `uvicorn app.main:app --host 0.0.0.0 --port 8000 --workers 2`, reachable only by Spring Boot (`ML_SERVICE_BASE_URL`).
- **Database:** Managed **MySQL 8.0+** (e.g., Aiven, TiDB Cloud, AWS RDS, or Azure Database for MySQL) with TLS enabled (`useSSL=true` in production JDBC URL).

---

## 3. Required Production Environment Secrets
Set these in your host's secret manager (never commit to Git):

| Service | Variable | Requirement |
|---|---|---|
| Backend | `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | Dedicated least-privilege MySQL app user (avoid `root` in prod). |
| Backend | `JWT_SECRET` | Cryptographically random `>= 64`-char secret. |
| Backend | `CORS_ALLOWED_ORIGINS` | Exact production frontend origin (e.g., `https://app.example.com`). |
| Backend | `ML_SERVICE_BASE_URL` | Private URL of FastAPI ML service. |
| Backend | `FILE_UPLOAD_DIR` | Persistent mounted volume path (survives redeploys). |
| Backend | `AUTH_RATE_LIMIT_TRUST_FORWARDED_FOR` | Set `true` only behind a trusted reverse proxy/load balancer. |
| Backend | `MAIL_MODE` | Replace `dev-log` with a real SMTP/transactional mail adapter before production launch. |
| Frontend | `VITE_API_BASE_URL` | Public HTTPS URL of Spring Boot `/api/v1`. |

---

## 4. Health Checks, Backups & Operations
- **Readiness / Liveness Probes:**
  - Backend: `GET /api/v1/health` and `GET /actuator/health`
  - ML Service: `GET /health`
- **Backups:** Enable automated daily snapshots on Managed MySQL plus periodic sync of the persistent `FILE_UPLOAD_DIR` volume.
- **Admin Bootstrap:** Set `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` once for initial provisioning, verify admin login, then unset `BOOTSTRAP_ADMIN_PASSWORD` from runtime env.
