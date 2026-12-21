# Windows Local Setup Guide (No Docker / No XAMPP)

This guide walks through setting up a clean clone of `agr-ms` on Windows 10/11 from scratch.

---

## 1. Prerequisites
Verify tools with `.\scripts\check-env.ps1`:

1. **Java JDK 21 LTS (Temurin recommended)** — *Note: JDK 27 also compiles cleanly because `backend/pom.xml` pins `<maven.compiler.release>21</maven.compiler.release>`.*
2. **Node.js 24 LTS (or current LTS/Node 26)** + `npm.cmd`.
   - If PowerShell blocks `npm.ps1` with `PSSecurityException`, either use `npm.cmd` or run once:
     ```powershell
     Set-ExecutionPolicy RemoteSigned -Scope CurrentUser
     ```
3. **MySQL Server 8.0+** running natively as a Windows service (`MySQL80`).
4. **Python 3.12.x** from [python.org](https://www.python.org/downloads/windows/) (check **"Add Python to PATH"** during installation).
5. **Git for Windows** & **Postman Desktop** (for API testing).

---

## 2. Create MySQL Database (`:3306`)
1. Confirm `MySQL80` is running (`Win + R` → `services.msc` → `MySQL80` = **Running**).
2. Open MySQL CLI (`mysql -u root -p`) or MySQL Workbench and run:
   ```sql
   CREATE DATABASE IF NOT EXISTS agr_ms
     CHARACTER SET utf8mb4
     COLLATE utf8mb4_unicode_ci;
   ```

---

## 3. Configure Environment Variables (`.env`)
Copy each `.env.example` to `.env` (never commit `.env` files to Git):

### A. Backend (`backend/.env`)
```powershell
cd backend
Copy-Item .env.example .env
```
Edit `backend/.env` and set:
- `DB_PASSWORD` — your local MySQL password.
- `JWT_SECRET` — a random string of **at least 32 characters**.
- `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` *(optional)* — creates an initial `ADMIN` account safely on startup without hardcoding credentials in source code or SQL. Once created, you may clear `BOOTSTRAP_ADMIN_PASSWORD`.

### B. ML Service (`ml-service/.env`)
```powershell
cd ..\ml-service
Copy-Item .env.example .env
```

### C. Frontend (`frontend/.env`)
```powershell
cd ..\frontend
Copy-Item .env.example .env
```

---

## 4. Startup Order & Ports

Open **three separate PowerShell terminals** from the repo root:

| Order | Service | Port | Startup Command | Verify |
|---|---|---|---|---|
| 1 | **MySQL 8.0** | `3306` | Windows service `MySQL80` | `mysql -u root -p -e "SHOW DATABASES;"` |
| 2 | **ML Service** | `8000` | `cd ml-service; py -3.12 -m venv .venv; .\.venv\Scripts\Activate.ps1; pip install -r requirements.txt; uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload` | `Invoke-RestMethod http://127.0.0.1:8000/health` |
| 3 | **Backend API** | `8080` | `cd backend; .\mvnw.cmd spring-boot:run` | `Invoke-RestMethod http://localhost:8080/api/v1/health` |
| 4 | **Frontend UI** | `5173` | `cd frontend; npm.cmd install; npm.cmd run dev` | Open `http://localhost:5173` |

> **Migrations:** When Spring Boot starts, **Flyway** automatically runs `V1__initial_schema.sql`, `V2__seed_reference_and_demo_data.sql`, `V3__auth_refresh_tokens.sql`, and `V4__demo_dashboard_seed.sql`, then Hibernate validates all 20 tables.

---

## 5. Postman Import
1. Open Postman Desktop → **Import**.
2. Import [docs/postman/agr-ms-complete.postman_collection.json](postman/agr-ms-complete.postman_collection.json) and [docs/postman/agr-ms-local.postman_environment.json](postman/agr-ms-local.postman_environment.json).
3. Select the **AGR-MS Local** environment and fill `farmerPassword` / `adminPassword` test values locally (never commit real passwords).

---

## 6. Backup, Restore & Logs
- **MySQL Backup:**
  ```powershell
  mysqldump -u root -p --single-transaction --routines --triggers agr_ms > agr_ms_backup.sql
  ```
- **MySQL Restore:**
  ```powershell
  mysql -u root -p agr_ms < agr_ms_backup.sql
  ```
- **Uploaded Crop Photos:** Back up the `backend/uploads/crops` directory alongside the database so `crop_images` paths stay aligned.
- **Logs:** Spring Boot logs appear in the backend terminal (including `[DEV MAIL MODE]` password reset tokens); FastAPI logs appear in the `ml-service` terminal.

---

## 7. Troubleshooting
- **`JWT_SECRET must be configured...` on backend boot:** Copy `backend/.env.example` to `backend/.env` and set `JWT_SECRET` to 32+ characters.
- **`npm.ps1 cannot be loaded`:** Run `npm.cmd` instead of `npm`, or enable `Set-ExecutionPolicy RemoteSigned -Scope CurrentUser`.
- **ML Service shows `fallback_active: true`:** Normal until you train a dataset with `python -m app.train --csv <dataset.csv>`. Spring Boot and the UI work seamlessly in fallback mode.
- **Forgot password email not arriving:** In local `MAIL_MODE=dev-log`, reset tokens are printed to the Spring Boot terminal console rather than sent over SMTP.
