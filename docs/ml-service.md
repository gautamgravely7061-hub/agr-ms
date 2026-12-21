# Python ML Microservice — Model Provenance & Contract

## Endpoints
- `GET /health`: Service readiness, `model_ready`, `fallback_active`, `model_version`, `dataset_source`.
- `GET /version`: Detailed provenance metadata (`model_metadata.json` when trained, or fallback notice) plus fertilizer/irrigation rule versions.
- `POST /predict/crop`: Ranked crop recommendations with reasons, `used_features`, `assumptions`, `warnings`, and `disclaimer`.
- `POST /recommend/fertilizer`: Rules-based nutrient gap evaluation (`LOW`, `ADEQUATE`, `HIGH`, `UNKNOWN`, `UNBENCHMARKED`), units (`kg/ha`, `%`), pH guidance, assumptions, and missing-input warnings. Never invents precise dosages when crop/soil calibration is missing.
- `POST /recommend/irrigation`: Rules-based irrigation advisory (`IRRIGATE`, `HOLD`, `MONITOR`) based on root-zone moisture, growth stage, soil type, temperature, and forecasted rainfall.

## Feature Mapping & Missing-Value Handling
| Request Field | Dataset Column | Preprocessing | Missing-Value Behavior |
|---|---|---|---|
| `nitrogen`, `phosphorus`, `potassium` | `N`, `P`, `K` | `SimpleImputer(median)` + `StandardScaler` | Imputed in ML pipeline; warned in response |
| `ph` | `ph` | Validated `0..14`, median imputed + scaled | Warned in response |
| `temperature`, `humidity`, `rainfall` | `temperature`, `humidity`, `rainfall` | Median imputed + scaled | Warned in response |
| `moisture`, `soil_type`, `season`, `location` | Contextual | Used directly in rules fallback; noted in assumptions for 7-feature ML model | Optional context |

## Honest ML & Fallback Policy
- Trained metrics (`accuracy`, `macro_f1`) are computed strictly on a held-out test split (`test_size=0.2`, `random_state=42`) and written to `models/model_metadata.json`.
- When no trained model artifact is loaded, `is_fallback=true` and `score=null` (`score_type="rules_rank_only"`) so rule-based matching never masquerades as statistical confidence.
