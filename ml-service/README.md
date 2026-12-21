# ML Service (Python FastAPI)

Standalone AI/ML microservice for the Agriculture Management System.

## 1. Setup (Windows PowerShell — Python 3.12)

```powershell
cd ml-service
Copy-Item .env.example .env
py -3.12 -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

## 2. Dataset Provenance & Training the Baseline Model

Place a legally accessible crop recommendation CSV (columns: `N, P, K, temperature, humidity, ph, rainfall, label`, e.g., the public Crop Recommendation dataset) at `ml-service/data/crop_recommendation.csv`, then run:

```powershell
python -m app.train --csv .\data\crop_recommendation.csv --source "Crop Recommendation Dataset (Kaggle)" --license "Verify dataset license"
```

This writes:
- `models/crop_model.joblib` (median imputer + standard scaler + `RandomForestClassifier`)
- `models/model_metadata.json` (dataset source/license, features, split sizes, accuracy/macro-F1, and limitations)

> **Fallback Behavior:** If `models/crop_model.joblib` is not present, the service automatically starts in **rules-based demo fallback mode** (`is_fallback = true`, `score = null`) so no statistical confidence scores are ever fabricated.

## 3. Run Server

```powershell
uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
```

Verify endpoints:

```powershell
Invoke-RestMethod http://127.0.0.1:8000/health
Invoke-RestMethod http://127.0.0.1:8000/version
```

## 4. Run Unit Tests

```powershell
pytest
```
