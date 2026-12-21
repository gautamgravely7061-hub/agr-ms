from typing import Literal
from pydantic import BaseModel, Field


class CropPredictionRequest(BaseModel):
    """Input contract for crop recommendation predictions."""

    nitrogen: float = Field(..., ge=0, le=1000, description="Soil Nitrogen (kg/ha or dataset N units)")
    phosphorus: float = Field(..., ge=0, le=1000, description="Soil Phosphorus (kg/ha or dataset P units)")
    potassium: float = Field(..., ge=0, le=1000, description="Soil Potassium (kg/ha or dataset K units)")
    ph: float = Field(..., ge=0, le=14, description="Soil pH (0-14)")
    moisture: float | None = Field(default=None, ge=0, le=100, description="Soil moisture (%)")
    temperature: float = Field(..., ge=-20, le=60, description="Ambient temperature (°C)")
    humidity: float = Field(..., ge=0, le=100, description="Relative air humidity (%)")
    rainfall: float = Field(..., ge=0, le=5000, description="Rainfall (mm)")
    soil_type: str | None = Field(default=None, max_length=50, description="e.g. ALLUVIAL, BLACK, RED, SANDY, LOAMY")
    season: str | None = Field(default=None, max_length=40, description="e.g. KHARIF, RABI, ZAID")
    location: str | None = Field(default=None, max_length=120, description="Optional district/state label")
    top_k: int = Field(default=3, ge=1, le=10)


class RankedCropSuggestion(BaseModel):
    crop: str
    rank: int
    score: float | None = Field(
        default=None,
        description="Calibrated class probability (0-1) from trained model; null when rules-based fallback is used.",
    )
    score_type: str
    reasons: list[str]


class CropPredictionResponse(BaseModel):
    recommendations: list[RankedCropSuggestion]
    model_version: str
    is_fallback: bool
    dataset_source: str
    used_features: dict[str, float | str | None]
    assumptions: list[str]
    warnings: list[str]
    disclaimer: str


class FertilizerRecommendationRequest(BaseModel):
    crop_name: str = Field(..., min_length=1, max_length=120)
    growth_stage: str | None = Field(default=None, max_length=60)
    soil_type: str | None = Field(default=None, max_length=50)
    nitrogen: float | None = Field(default=None, ge=0, description="Measured Nitrogen (kg/ha)")
    phosphorus: float | None = Field(default=None, ge=0, description="Measured Phosphorus (kg/ha)")
    potassium: float | None = Field(default=None, ge=0, description="Measured Potassium (kg/ha)")
    ph: float | None = Field(default=None, ge=0, le=14, description="Soil pH (0-14)")
    soil_moisture: float | None = Field(default=None, ge=0, le=100, description="Soil moisture (%)")


class FertilizerRecommendationResponse(BaseModel):
    crop_name: str
    is_rules_based: bool
    rule_version: str
    units: dict[str, str]
    used_inputs: dict[str, float | str | None]
    nutrient_gaps: dict[str, str]
    suggested_actions: list[str]
    ph_guidance: str | None
    assumptions: list[str]
    warnings: list[str]
    explanation: str
    disclaimer: str


class IrrigationRecommendationRequest(BaseModel):
    crop_name: str = Field(..., min_length=1, max_length=120)
    growth_stage: str | None = Field(default=None, max_length=60)
    soil_type: str | None = Field(default=None, max_length=50)
    soil_moisture: float | None = Field(default=None, ge=0, le=100, description="Root-zone soil moisture (%)")
    temperature: float | None = Field(default=None, ge=-20, le=60, description="Current ambient temperature (°C)")
    humidity: float | None = Field(default=None, ge=0, le=100, description="Relative air humidity (%)")
    forecast_rain_mm: float | None = Field(default=None, ge=0, description="Upcoming 24-48h forecast rainfall (mm)")
    forecast_max_temp_c: float | None = Field(default=None, ge=-20, le=60, description="Forecast max temperature (°C)")


class IrrigationRecommendationResponse(BaseModel):
    crop_name: str
    action: Literal["IRRIGATE", "HOLD", "MONITOR"]
    urgency: Literal["HIGH", "MODERATE", "LOW"]
    is_rules_based: bool
    rule_version: str
    schedule_note: str
    used_inputs: dict[str, float | str | None]
    rationale: list[str]
    assumptions: list[str]
    warnings: list[str]
    explanation: str
    disclaimer: str
