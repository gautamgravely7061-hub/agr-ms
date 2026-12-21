# Database Directory

- **Migration Engine:** Flyway (`backend/src/main/resources/db/migration/`)
- **Schema Documentation:** [docs/database-schema.md](../docs/database-schema.md)
- **Canonical Files:**
  - `V1__initial_schema.sql` — Normalized 19-table MySQL 8.0 schema (PKs, FKs, constraints, indexes, timestamps).
  - `V2__seed_reference_and_demo_data.sql` — Admin reference catalogs (`soil_reference_benchmarks`, `master_crops`, `disease_pest_reference`) and clearly marked local demo records (with locked non-plaintext password hashes).

## Running Migrations Locally (Windows PowerShell)

1. Ensure MySQL Windows service (`MySQL80`) is running.
2. Copy `backend/.env.example` to `backend/.env` and set `DB_PASSWORD`.
3. Start Spring Boot — Flyway automatically creates/migrates `agr_ms` and Hibernate validates every entity:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
