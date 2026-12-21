# Complete API Reference

**Spring Boot Base URL:** `http://localhost:8080/api/v1`  
**Python ML Base URL (internal, called by Spring Boot):** `http://127.0.0.1:8000`

---

## 1. Health & Authentication (`/api/v1`)
| Method & Path | Role | Purpose |
|---|---|---|
| `GET /health` | Public | Backend service status & version |
| `POST /auth/register` | Public | Register `FARMER` account + profile; returns access & refresh tokens |
| `POST /auth/login` | Public | Farmer login |
| `POST /auth/admin/login` | Public | Admin login |
| `POST /auth/refresh` | Public | Rotate refresh token & issue new access token |
| `POST /auth/logout` | Auth / Optional | Revoke refresh token |
| `POST /auth/forgot-password` | Public | Issue reset token (`[DEV MAIL MODE]` logged locally) |
| `POST /auth/reset-password` | Public | Complete password reset & revoke active sessions |
| `GET /me/profile` | `FARMER`, `ADMIN` | Retrieve authenticated user profile |
| `PUT /me/profile` | `FARMER` | Update farmer profile & farm coordinates |

## 2. Farmer Dashboard & Farm Plots
| Method & Path | Role | Purpose |
|---|---|---|
| `GET /farmer/dashboard` | `FARMER` | DB-calculated KPIs, latest soil, weather, AI summary, recent crops |
| `GET /plots` | `FARMER` | List farmer's plots |
| `POST /plots` | `FARMER` | Create plot |
| `PUT /plots/{id}` | `FARMER` | Update owned plot |
| `DELETE /plots/{id}` | `FARMER` | Delete owned plot (`409` if crops exist) |

## 3. Crop Lifecycle, Fertilizers & Irrigations
| Method & Path | Role | Purpose |
|---|---|---|
| `GET /crops` | `FARMER` | Search & filter (`search`, `status`, `plotId`, `page`, `size`) |
| `POST /crops` | `FARMER` | Create crop on owned plot |
| `GET /crops/{id}` | `FARMER` | Crop detail, fertilizer logs, irrigation schedules, timeline |
| `PUT /crops/{id}` | `FARMER` | Update owned crop |
| `DELETE /crops/{id}` | `FARMER` | Delete owned crop |
| `POST /crops/{id}/fertilizers` | `FARMER` | Log fertilizer application |
| `DELETE /crops/{id}/fertilizers/{logId}` | `FARMER` | Delete fertilizer log |
| `POST /crops/{id}/irrigations` | `FARMER` | Add irrigation schedule |
| `PATCH /crops/{id}/irrigations/{scheduleId}` | `FARMER` | Update status (`COMPLETED` sets `completedAt`) |
| `DELETE /crops/{id}/irrigations/{scheduleId}` | `FARMER` | Delete irrigation schedule |

## 4. Soil Management & Reference Lookups
| Method & Path | Role | Purpose |
|---|---|---|
| `GET /plots/{plotId}/soil` | `FARMER` | Plot soil profile, latest reading, trend deltas, reading history |
| `PUT /plots/{plotId}/soil-profile` | `FARMER` | Create/update plot soil profile |
| `POST /plots/{plotId}/soil-readings` | `FARMER` | Log validated reading (`pH`, `N`, `P`, `K`, `moisture`, `source`) |
| `DELETE /plots/{plotId}/soil-readings/{readingId}` | `FARMER` | Delete soil reading |
| `GET /reference/master-crops` | `FARMER`, `ADMIN` | Active crop catalog options |
| `GET /reference/soil-benchmarks` | `FARMER`, `ADMIN` | Active soil classifications & benchmarks |
| `GET /reference/diseases-pests` | `FARMER`, `ADMIN` | Search informational disease/pest knowledge base |

## 5. Monitoring & Private Crop Images
| Method & Path | Role | Purpose |
|---|---|---|
| `GET /crops/{cropId}/monitoring` | `FARMER` | Chronological monitoring history with image metadata |
| `POST /crops/{cropId}/monitoring` | `FARMER` | Record growth, health, disease/pest, moisture observation |
| `DELETE /crops/{cropId}/monitoring/{logId}` | `FARMER` | Delete log & associated disk images |
| `POST /monitoring/{logId}/images` | `FARMER` | Upload crop image (`.jpg/.png/.webp`, `<= 5 MB`, magic-byte verified) |
| `GET /images/{imageId}` | `FARMER` (owner), `ADMIN` | Serve private image with `X-Content-Type-Options: nosniff` |
| `DELETE /images/{imageId}` | `FARMER` | Delete owned image |

## 6. Weather, AI Recommendations, Reports & Notifications
| Method & Path | Role | Purpose |
|---|---|---|
| `GET /weather/overview` | `FARMER` | Current, 7-day forecast, historical snapshots, alerts & climate tips |
| `GET /weather/alerts` | `FARMER` | List farmer's weather alerts |
| `PATCH /weather/alerts/{alertId}/acknowledge` | `FARMER` | Acknowledge owned alert |
| `POST /recommendations/crop` | `FARMER` | Generate & persist crop recommendation (calls Python ML + fallback) |
| `POST /recommendations/fertilizer` | `FARMER` | Generate & persist fertilizer guidance |
| `POST /recommendations/irrigation` | `FARMER` | Generate & persist irrigation advisory |
| `GET /recommendations/history` | `FARMER` | Paginated recommendation audit history |
| `GET /reports/crops` | `FARMER` | Date/status/plot-filtered crop summary report |
| `GET /reports/crops/export?format=csv` | `FARMER` | Download formula-safe CSV matching filters |
| `GET /notifications` | `FARMER`, `ADMIN` | Paginated in-app notifications (`unreadOnly` filter) |
| `POST /notifications/check-reminders` | `FARMER` | Trigger idempotent UTC reminder check |
| `PATCH /notifications/{id}/read` | `FARMER`, `ADMIN` | Mark notification read |
| `PATCH /notifications/read-all` | `FARMER`, `ADMIN` | Mark all unread notifications read |

## 7. Admin Governance Endpoints (`ADMIN` Only)
| Method & Path | Role | Purpose |
|---|---|---|
| `GET /admin/ping` | `ADMIN` | Verify admin session |
| `GET /admin/overview` | `ADMIN` | Platform counts (farmers, crops, catalogs, recommendations) |
| `GET /admin/farmers` | `ADMIN` | Search/filter/paginate farmers + activity counts (no secrets) |
| `PUT /admin/farmers/{userId}` | `ADMIN` | Update farmer metadata/status/verification |
| `PATCH /admin/farmers/{userId}/status` | `ADMIN` | Verify, suspend (revokes refresh tokens), or reactivate |
| `DELETE /admin/farmers/{userId}` | `ADMIN` | Safely delete farmer account + record audit log |
| `GET/POST/PUT /admin/master-crops` | `ADMIN` | Manage master crop catalog |
| `GET/POST/PUT /admin/soil-benchmarks` | `ADMIN` | Manage soil reference benchmarks |
| `GET/POST/PUT /admin/diseases-pests` | `ADMIN` | Manage disease & pest knowledge base |
| `GET /admin/recommendations` | `ADMIN` | Audit platform-wide AI/fallback recommendations |
| `GET /admin/audit-logs` | `ADMIN` | Inspect security & governance audit logs |

## 8. Python FastAPI ML Service (`http://127.0.0.1:8000`)
- `GET /health` — Service readiness, `model_ready`, `fallback_active`, `model_version`, `dataset_source`
- `GET /version` — Full model/dataset provenance & fertilizer/irrigation rule versions
- `POST /predict/crop` — Ranked crop suggestions (`RandomForest` pipeline or rules fallback)
- `POST /recommend/fertilizer` — Nutrient gap evaluation & cautious guidance
- `POST /recommend/irrigation` — Irrigation timing & water conservation advisory
