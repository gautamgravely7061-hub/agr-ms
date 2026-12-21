from pathlib import Path
import pandas as pd
from fastapi.testclient import TestClient

from app.crop_engine import CropRecommendationEngine
from app.main import app
from app.schemas import CropPredictionRequest
from app.train import train_pipeline

client = TestClient(app)


def test_predict_crop_requires_all_mandatory_soil_and_weather_inputs() -> None:
    missing_npk = client.post(
        "/predict/crop",
        json={
            "ph": 6.5,
            "temperature": 26.0,
            "humidity": 80.0,
            "rainfall": 200.0,
        },
    )
    assert missing_npk.status_code == 422

    missing_weather = client.post(
        "/predict/crop",
        json={
            "nitrogen": 90,
            "phosphorus": 42,
            "potassium": 43,
            "ph": 6.5,
        },
    )
    assert missing_weather.status_code == 422


def test_predict_crop_rejects_invalid_ph_and_out_of_range_inputs() -> None:
    bad_ph = client.post(
        "/predict/crop",
        json={
            "nitrogen": 90,
            "phosphorus": 42,
            "potassium": 43,
            "ph": 15.2,
            "temperature": 23.0,
            "humidity": 80.0,
            "rainfall": 200.0,
        },
    )
    assert bad_ph.status_code == 422

    bad_humidity = client.post(
        "/predict/crop",
        json={
            "nitrogen": 90,
            "phosphorus": 42,
            "potassium": 43,
            "ph": 6.5,
            "temperature": 23.0,
            "humidity": 120.0,
            "rainfall": 200.0,
        },
    )
    assert bad_humidity.status_code == 422


def test_training_pipeline_and_trained_inference(tmp_path: Path) -> None:
    rows = []
    for i in range(12):
        rows.append({"N": 90 + i, "P": 42, "K": 43, "temperature": 23.0, "humidity": 82.0, "ph": 6.4, "rainfall": 210.0, "label": "rice"})
        rows.append({"N": 25 + i, "P": 60, "K": 20, "temperature": 19.0, "humidity": 45.0, "ph": 6.8, "rainfall": 60.0, "label": "chickpea"})

    csv_path = tmp_path / "sample_crops.csv"
    pd.DataFrame(rows).to_csv(csv_path, index=False)

    model_path = tmp_path / "crop_model.joblib"
    meta_path = tmp_path / "model_metadata.json"

    metadata = train_pipeline(
        csv_path=csv_path,
        model_out=model_path,
        metadata_out=meta_path,
        dataset_source="Test fixture dataset",
        dataset_license="MIT (test fixture)",
    )
    assert model_path.exists()
    assert meta_path.exists()
    assert 0.0 <= metadata["metrics"]["accuracy"] <= 1.0

    engine = CropRecommendationEngine(model_path=model_path, metadata_path=meta_path)
    assert engine.model_ready is True

    result = engine.predict(
        CropPredictionRequest(
            nitrogen=92,
            phosphorus=42,
            potassium=43,
            temperature=23.5,
            humidity=80,
            ph=6.5,
            rainfall=205,
            soil_type="ALLUVIAL",
            season="KHARIF",
            top_k=2,
        )
    )
    assert result.is_fallback is False
    assert result.recommendations[0].crop == "rice"
    assert result.recommendations[0].score is not None
    assert 0.0 <= result.recommendations[0].score <= 1.0
    assert len(result.recommendations[0].reasons) >= 2
    joined_reasons = " ".join(result.recommendations[0].reasons)
    assert "KHARIF" in joined_reasons
    assert "ALLUVIAL" in joined_reasons
