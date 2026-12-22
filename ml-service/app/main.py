from datetime import datetime, timezone
from typing import Any

from fastapi import FastAPI

from app.advisory_engine import (
    FERTILIZER_RULE_VERSION,
    IRRIGATION_RULE_VERSION,
    recommend_fertilizer,
    recommend_irrigation,
)
from app.config import settings
from app.crop_engine import CropRecommendationEngine
from app.schemas import (
    CropPredictionRequest,
    CropPredictionResponse,
    FertilizerRecommendationRequest,
    FertilizerRecommendationResponse,
    IrrigationRecommendationRequest,
    IrrigationRecommendationResponse,
)

app = FastAPI(
    title="Agriculture Management System - ML Service",
    version=settings.service_version,
    description="FastAPI microservice for crop, fertilizer, and irrigation recommendations.",
)

crop_engine = CropRecommendationEngine(
    model_path=settings.ml_model_path,
    metadata_path=settings.ml_metadata_path,
)


@app.get("/health")
def health_check() -> dict[str, Any]:
    """Return service readiness and model artifact status."""
    provenance = crop_engine.get_provenance()
    return {
        "status": "UP",
        "service": settings.service_name,
        "version": settings.service_version,
        "environment": settings.ml_environment,
        "model_ready": crop_engine.model_ready,
        "fallback_active": not crop_engine.model_ready,
        "model_version": provenance.get("model_version"),
        "dataset_source": provenance.get("dataset_source"),
        "timestamp": datetime.now(timezone.utc).isoformat(),
    }


@app.get("/version")
def version_info() -> dict[str, Any]:
    """Return service version and documented dataset/model provenance."""
    return {
        "service": settings.service_name,
        "version": settings.service_version,
        "model_ready": crop_engine.model_ready,
        "fallback_active": not crop_engine.model_ready,
        "fertilizer_rule_version": FERTILIZER_RULE_VERSION,
        "irrigation_rule_version": IRRIGATION_RULE_VERSION,
        "provenance": crop_engine.get_provenance(),
    }


@app.post("/predict/crop", response_model=CropPredictionResponse)
def predict_crop(request: CropPredictionRequest) -> CropPredictionResponse:
    """Return ranked crop suggestions using trained ML pipeline or labeled rules fallback."""
    return crop_engine.predict(request)


@app.post("/recommend/fertilizer", response_model=FertilizerRecommendationResponse)
def recommend_fertilizer_endpoint(
    request: FertilizerRecommendationRequest,
) -> FertilizerRecommendationResponse:
    """Return rules-based nutrient gap analysis and cautious fertilizer guidance."""
    return recommend_fertilizer(request)


@app.post("/recommend/irrigation", response_model=IrrigationRecommendationResponse)
def recommend_irrigation_endpoint(
    request: IrrigationRecommendationRequest,
) -> IrrigationRecommendationResponse:
    """Return rules-based irrigation timing and water conservation guidance."""
    return recommend_irrigation(request)


if __name__ == "__main__":
    import uvicorn

    uvicorn.run("app.main:app", host=settings.ml_host, port=settings.ml_port)
