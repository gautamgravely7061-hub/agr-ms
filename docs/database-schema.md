# Database Schema & Migrations (MySQL 8.0 + Flyway)

**Migration Tool:** Flyway (`flyway-core` + `flyway-mysql`)  
**Canonical Migration Path:** `backend/src/main/resources/db/migration/`  
**Hibernate Mode:** `spring.jpa.hibernate.ddl-auto=validate`

---

## Entity Relationship Diagram

```mermaid
erDiagram
    users ||--o| farmer_profiles : "1:1"
    users ||--o{ refresh_tokens : "1:N"
    users ||--o{ password_reset_tokens : "1:N"
    users ||--o{ notifications : "1:N"
    users ||--o{ audit_logs : "1:N"
    farmer_profiles ||--o{ farm_plots : "1:N"
    farm_plots ||--o| soil_profiles : "1:1"
    soil_profiles ||--o{ soil_readings : "1:N"
    soil_reference_benchmarks ||--o{ soil_profiles : "optional ref"
    farm_plots ||--o{ crops : "1:N"
    master_crops ||--o{ crops : "optional ref"
    crops ||--o{ fertilizer_logs : "1:N"
    crops ||--o{ irrigation_schedules : "1:N"
    crops ||--o{ crop_monitoring_logs : "1:N"
    disease_pest_reference ||--o{ crop_monitoring_logs : "optional ref"
    crop_monitoring_logs ||--o{ crop_images : "1:N"
    farmer_profiles ||--o{ weather_snapshots : "1:N"
    farmer_profiles ||--o{ weather_alerts : "1:N"
    farmer_profiles ||--o{ recommendations : "1:N"
```

---

## Table-by-Table Explanation (20 Tables)

| # | Table | Migration | Purpose & Relationships | Delete Behavior |
|---|---|---|---|---|
| 1 | `users` | `V1` | Auth accounts (`email` unique, BCrypt `password_hash`, `role` [`FARMER`\|`ADMIN`], `status`). | Root entity |
| 2 | `refresh_tokens` | `V3` | Revocable SHA-256-hashed refresh tokens for JWT rotation & logout/suspension invalidation. | `CASCADE` on `users` |
| 3 | `password_reset_tokens` | `V1` | Hashed single-use password reset tokens (`token_hash` unique, `expires_at`, `used_at`). | `CASCADE` on `users` |
| 4 | `farmer_profiles` | `V1` | Farmer personal & farm location metadata (`user_id` unique FK, `latitude`, `longitude`). | `CASCADE` on `users` |
| 5 | `farm_plots` | `V1` | Individual plots owned by a farmer (`farmer_id`, `area_value`, `area_unit`). | `CASCADE` on `farmer_profiles` |
| 6 | `soil_reference_benchmarks` | `V1` | Admin-managed soil types (`ALLUVIAL`, `BLACK`, `RED`, `SANDY`, `LOAMY`) & NPK/pH benchmarks. | `SET NULL` on `created_by` |
| 7 | `soil_profiles` | `V1` | 1:1 soil profile per `farm_plots` (`plot_id` unique FK, `soil_type`, `baseline_moisture_pct`). | `CASCADE` on `farm_plots`; `SET NULL` on benchmark |
| 8 | `soil_readings` | `V1` | Historical lab/manual/sensor readings (`ph`, `N`, `P`, `K`, `moisture_pct`). Nullable fields distinguish missing data from `0`. | `CASCADE` on `soil_profiles` |
| 9 | `master_crops` | `V1` | Admin-managed crop catalog (`crop_name` unique, pH/temp ranges, guidelines). | `SET NULL` on `created_by` |
| 10 | `disease_pest_reference` | `V1` | Admin-managed disease/pest knowledge base (`entry_type`, symptoms, prevention/correction). | `SET NULL` on `created_by` |
| 11 | `crops` | `V1` | Farmer crop lifecycle records (`farmer_id`, `plot_id`, dates, `status`, `growth_stage`). | `CASCADE` on `farmer_profiles`; `RESTRICT` on `farm_plots` |
| 12 | `fertilizer_logs` | `V1` | Fertilizer applications per crop (`fertilizer_name`, `npk_ratio`, `quantity_value`, `applied_at`). | `CASCADE` on `crops` |
| 13 | `irrigation_schedules` | `V1` | Planned & completed watering schedules per crop (`scheduled_date`, `water_amount_liters`, `status`). | `CASCADE` on `crops` |
| 14 | `crop_monitoring_logs` | `V1` | Chronological growth, health, disease, pest, and moisture checks per crop. | `CASCADE` on `crops`; `SET NULL` on `disease_ref_id` |
| 15 | `crop_images` | `V1` | **Metadata only** (`storage_key`, `relative_path`, `content_type`, `file_size_bytes`). Binaries live on disk. | `CASCADE` on `crop_monitoring_logs` & `farmer_profiles` |
| 16 | `weather_snapshots` | `V1` | Cached Open-Meteo `CURRENT` / `DAILY_FORECAST` / `HISTORICAL` snapshots by coordinates. | `CASCADE` on `farmer_profiles` |
| 17 | `weather_alerts` | `V1` | Heavy rain, drought, heatwave, frost, and storm alerts (`is_demo` distinguishes demo vs live). | `CASCADE` on `farmer_profiles` |
| 18 | `recommendations` | `V1` | Auditable AI/rule recommendations (`rec_type`, `input_snapshot_json`, `output_json`, `model_version`, `is_fallback`). | `CASCADE` on `farmer_profiles`; `SET NULL` on `plot_id`/`crop_id` |
| 19 | `notifications` | `V1` | User reminders & alerts with `dedupe_key` unique index for idempotency and `is_read` state. | `CASCADE` on `users` |
| 20 | `audit_logs` | `V1` | Security & admin governance audit trail (`actor_user_id`, `action`, `entity_type`, `entity_id`). | `SET NULL` on `users` |
