# Final-Year Project Live Demonstration Script (5–8 Minutes)

This script demonstrates **only implemented features** verified in the codebase.

---

## 1. Pre-Demo Preparation & Safe Demo Accounts

1. **Start Services in Order:**
   - Ensure Windows service `MySQL80` (`:3306`) is running and database `agr_ms` exists.
   - Start **ML Service (`:8000`)** (`uvicorn app.main:app --host 127.0.0.1 --port 8000`). *(Note: if Python 3.12 is not installed or ML service is intentionally stopped, Spring Boot's degraded fallback handles it gracefully.)*
   - Configure `backend/.env` with `DB_PASSWORD`, 32+ char `JWT_SECRET`, and env-only admin bootstrap:
     ```env
     BOOTSTRAP_ADMIN_EMAIL=admin.demo@local.test
     BOOTSTRAP_ADMIN_PASSWORD=<choose-local-demo-password>
     ```
   - Start **Backend (`:8080`)**: `cd backend; .\mvnw.cmd spring-boot:run`
   - Start **Frontend (`:5173`)**: `cd frontend; npm.cmd run dev`
2. **Create Sample Farmer Account (Safe Local Registration):**
   - Open `http://localhost:5173/register` and register e.g. `Asha Patil` (`asha.demo@local.test`), district `Pune`, state `Maharashtra`.
   - *(Note: `V2` SQL seed users `farmer.demo@agrms.local` and `admin.demo@agrms.local` intentionally have locked sentinel hashes and cannot log in—no plaintext passwords are stored in SQL or code.)*

---

## 2. Minute-by-Minute Walkthrough (7.5 Minutes)

### `0:00 – 1:00` | Architecture, Auth & Farm Profile
1. Open `/` (`LandingPage`) — point out live `API UP` badge from `GET /api/v1/health`.
2. Sign in as the sample farmer (`/login`) → opens `/farmer/dashboard` (all counts start at real `0` DB values, no fake numbers).
3. Open **My Profile** (`/farmer/profile`):
   - Enter farm coordinates (`18.5204`, `73.8567` for Pune) and click **Save Profile**.
   - Under **My Farm Plots**, add `North Irrigated Plot` (`3.0 ACRE`, `Drip`).

### `1:00 – 2:30` | Soil Health & Crop Lifecycle
1. Open **Soil Health** (`/farmer/soil`):
   - Save Soil Profile (`LOAMY`), highlighting the reference benchmark range.
   - Log a Soil Reading (`pH = 6.7`, `N = 85`, `P = 40`, `K = 190`, `Moisture = 28%`, `Source = LAB`), noting that leaving any field blank stores `NULL` (`Not measured`) rather than `0`.
2. Open **Crops** (`/farmer/crops`):
   - Use **Catalog Quick-Fill** (`Wheat`) or enter `Wheat` (`HD-2967`), `2.0 ACRE`, planted 30 days ago, expected harvest 5 days from today, status `ACTIVE`.
   - Demonstrate search/status/plot filters, then click **Timeline** (`/farmer/crops/:id`).
   - Add one **Fertilizer Log** (`Urea`, `46-0-0`, `40 KG`) and one **Irrigation Schedule** (`tomorrow`, `900 L`, `Drip`), showing the **Cultivation Timeline** updating chronologically.

### `2:30 – 3:30` | Crop Monitoring & Secure Image Upload
1. Click **Field Monitoring** (`/farmer/monitoring`):
   - Point out the explicit notice: manual observation + informational Disease/Pest KB (no fabricated CV disease diagnosis).
   - Add an observation (`MODERATE_STRESS`, moisture `28%`, linked to a reference entry) and upload a `.jpg`/`.png` field photo (`<= 5 MB`), explaining magic-byte verification, UUID storage outside MySQL, and `Authorization: Bearer` private image rendering.

### `3:30 – 4:30` | Weather & Climate Intelligence
1. Open **Weather & Climate** (`/farmer/weather`):
   - Show live Open-Meteo current conditions, **7-Day Forecast (Predicted)**, and the separate **Historical Weather Snapshots (Recorded Archive)** table.
   - Explain configurable thresholds (`50 mm/day` heavy rain, `5` dry days, `40 °C` heatwave) and climate-based farming suggestions.

### `4:30 – 5:45` | AI Recommendation & Dataset/Model Honesty
1. Open **AI Advisory** (`/farmer/recommendations`):
   - Run **Crop Recommendation** (select `North Irrigated Plot` + `RABI`) → show ranked crops, reasons, `model_version`, `assumptions`, `warnings`, and `disclaimer`.
   - Mention ML provenance transparently: if `crop_model.joblib` is not trained on a public CSV, FastAPI activates `rules-crop-fallback-v1` with `score = null` so statistical confidence is never fabricated.
   - Run **Irrigation Advisory** for `Wheat` → show `action`, `urgency`, `schedule_note`, and `Auditable Recommendation History`.

### `5:45 – 6:45` | Reports, CSV Export & Scheduled Reminders
1. Open **Reports & Alerts** (`/farmer/reports`):
   - Click **Check Due Reminders** → shows newly generated idempotent UTC reminders (`Irrigation Reminder`, `Harvest Window`, etc.); click again to show `0` duplicates.
   - Filter Crop Report by status/date and click **Export CSV** to download `crop-report.csv`.
   - Return briefly to **Dashboard** (`/farmer/dashboard`) to show all KPIs (`1` crop, `1` active, soil status, weather, AI summary) now populated from real MySQL records.

### `6:45 – 7:30` | Admin Governance Journey
1. Logout and sign in at `/admin/login` using the bootstrap Admin account.
2. Walk through:
   - `/admin`: Platform counts + Governance `audit_logs`.
   - `/admin/farmers`: Search/filter farmers, verify/suspend/reactivate (noting no password hashes are ever exposed).
   - `/admin/reference-data`: Master Crop Catalog, Soil Benchmarks, Disease/Pest KB.
   - `/admin/recommendations`: Inspect full `inputSnapshotJson` / `outputJson` audit trail.

### `7:30 – 8:00` | Failure-Handling Demonstration
1. **ML Service Down:** Stop `uvicorn` (`:8000`) and submit a Crop Recommendation as a farmer → Spring Boot catches timeout/connection failure via `HttpMlServiceClient` and returns `backend-degraded-fallback-v1` without crashing the dashboard.
2. **RBAC Isolation:** Show in Postman (or browser network tab) that a `FARMER` JWT calling `GET /api/v1/admin/farmers` receives `403 Forbidden`.
