from __future__ import annotations

import json
from dataclasses import dataclass
from pathlib import Path
from typing import Any

import joblib
import numpy as np
import pandas as pd

from app.schemas import CropPredictionRequest, CropPredictionResponse, RankedCropSuggestion
from app.train import FEATURE_COLUMNS

ADVISORY_DISCLAIMER = (
    "Recommendations are data/rule-based decision support only, not guaranteed yield forecasts or certified agronomic advice."
)


@dataclass(frozen=True)
class CropRuleProfile:
    crop: str
    ph_range: tuple[float, float]
    temp_range: tuple[float, float]
    rain_range: tuple[float, float]
    n_min: float
    soils: tuple[str, ...]
    seasons: tuple[str, ...]
    note: str


FALLBACK_PROFILES: list[CropRuleProfile] = [
    CropRuleProfile(
        crop="rice",
        ph_range=(5.5, 7.0),
        temp_range=(20.0, 35.0),
        rain_range=(150.0, 300.0),
        n_min=80.0,
        soils=("ALLUVIAL", "LOAMY", "BLACK"),
        seasons=("KHARIF",),
        note="Thrives in warm, high-moisture or high-rainfall conditions.",
    ),
    CropRuleProfile(
        crop="wheat",
        ph_range=(6.0, 7.5),
        temp_range=(12.0, 25.0),
        rain_range=(40.0, 120.0),
        n_min=60.0,
        soils=("ALLUVIAL", "LOAMY", "BLACK"),
        seasons=("RABI",),
        note="Suited for cool rabi temperatures and balanced loam/alluvial soils.",
    ),
    CropRuleProfile(
        crop="maize",
        ph_range=(5.8, 7.2),
        temp_range=(18.0, 32.0),
        rain_range=(60.0, 150.0),
        n_min=70.0,
        soils=("LOAMY", "ALLUVIAL", "RED"),
        seasons=("KHARIF", "RABI"),
        note="Adaptable cereal performing well in well-drained loam with adequate nitrogen.",
    ),
    CropRuleProfile(
        crop="cotton",
        ph_range=(6.0, 8.2),
        temp_range=(21.0, 35.0),
        rain_range=(50.0, 130.0),
        n_min=50.0,
        soils=("BLACK", "ALLUVIAL", "LOAMY"),
        seasons=("KHARIF",),
        note="Well-matched to moisture-retentive black/regur and neutral-alkaline soils.",
    ),
    CropRuleProfile(
        crop="chickpea",
        ph_range=(6.0, 7.8),
        temp_range=(15.0, 28.0),
        rain_range=(20.0, 80.0),
        n_min=15.0,
        soils=("LOAMY", "BLACK", "SANDY", "RED"),
        seasons=("RABI",),
        note="Lower nitrogen demand pulse crop resilient under moderate/low rainfall.",
    ),
    CropRuleProfile(
        crop="groundnut",
        ph_range=(5.8, 7.0),
        temp_range=(22.0, 33.0),
        rain_range=(50.0, 125.0),
        n_min=20.0,
        soils=("SANDY", "RED", "LOAMY"),
        seasons=("KHARIF", "ZAID"),
        note="Prefers friable sandy or red loamy soils for pod development.",
    ),
]


CROP_SEASON_MAP: dict[str, tuple[str, ...]] = {
    "rice": ("KHARIF",),
    "wheat": ("RABI",),
    "maize": ("KHARIF", "RABI"),
    "chickpea": ("RABI",),
    "kidneybeans": ("KHARIF", "RABI"),
    "pigeonpeas": ("KHARIF",),
    "mothbeans": ("KHARIF",),
    "mungbean": ("KHARIF", "ZAID"),
    "blackgram": ("KHARIF", "ZAID"),
    "lentil": ("RABI",),
    "pomegranate": ("PERENNIAL", "KHARIF", "RABI"),
    "banana": ("PERENNIAL", "KHARIF"),
    "mango": ("PERENNIAL", "ZAID"),
    "grapes": ("PERENNIAL", "RABI"),
    "watermelon": ("ZAID",),
    "muskmelon": ("ZAID",),
    "apple": ("PERENNIAL", "RABI"),
    "orange": ("PERENNIAL", "RABI"),
    "papaya": ("PERENNIAL", "KHARIF"),
    "coconut": ("PERENNIAL",),
    "cotton": ("KHARIF",),
    "jute": ("KHARIF",),
    "coffee": ("PERENNIAL", "KHARIF"),
}

CROP_SOIL_MAP: dict[str, tuple[str, ...]] = {
    "rice": ("ALLUVIAL", "CLAYEY", "LOAMY"),
    "wheat": ("ALLUVIAL", "LOAMY", "BLACK"),
    "maize": ("LOAMY", "ALLUVIAL", "RED"),
    "chickpea": ("LOAMY", "BLACK", "SANDY", "RED"),
    "kidneybeans": ("LOAMY", "ALLUVIAL"),
    "pigeonpeas": ("BLACK", "RED", "LOAMY"),
    "mothbeans": ("SANDY", "RED"),
    "mungbean": ("LOAMY", "SANDY", "ALLUVIAL"),
    "blackgram": ("BLACK", "LOAMY", "CLAYEY"),
    "lentil": ("LOAMY", "ALLUVIAL", "BLACK"),
    "pomegranate": ("LOAMY", "RED", "SANDY"),
    "banana": ("ALLUVIAL", "LOAMY", "CLAYEY"),
    "mango": ("ALLUVIAL", "LOAMY", "RED"),
    "grapes": ("LOAMY", "RED", "BLACK"),
    "watermelon": ("SANDY", "LOAMY"),
    "muskmelon": ("SANDY", "LOAMY"),
    "apple": ("LOAMY", "ALLUVIAL"),
    "orange": ("LOAMY", "ALLUVIAL", "BLACK"),
    "papaya": ("LOAMY", "ALLUVIAL", "SANDY"),
    "coconut": ("SANDY", "ALLUVIAL", "RED", "LOAMY"),
    "cotton": ("BLACK", "ALLUVIAL", "LOAMY"),
    "jute": ("ALLUVIAL", "CLAYEY", "LOAMY"),
    "coffee": ("RED", "LOAMY"),
}


class CropRecommendationEngine:
    """Loads a trained scikit-learn Pipeline if present, otherwise runs a documented rules fallback."""

    def __init__(self, model_path: str | Path, metadata_path: str | Path) -> None:
        self.model_path = Path(model_path)
        self.metadata_path = Path(metadata_path)
        self.pipeline: Any = None
        self.metadata: dict[str, Any] | None = None
        self.reload()

    def reload(self) -> None:
        self.pipeline = None
        self.metadata = None
        if self.model_path.exists():
            self.pipeline = joblib.load(self.model_path)
        if self.metadata_path.exists():
            self.metadata = json.loads(self.metadata_path.read_text(encoding="utf-8"))

    @property
    def model_ready(self) -> bool:
        return self.pipeline is not None

    def get_provenance(self) -> dict[str, Any]:
        if self.metadata:
            return self.metadata
        return {
            "model_version": "rules-crop-fallback-v1",
            "dataset_source": "None loaded (rules-based agronomic demo fallback active)",
            "dataset_license": "N/A (rule-based fallback)",
            "limitations": [
                "No trained ML model artifact found at ML_MODEL_PATH.",
                "Using clearly labeled rules-based demo fallback without fabricated ML probability scores.",
                "Run python -m app.train --csv <dataset.csv> to generate crop_model.joblib.",
            ],
        }

    def predict(self, req: CropPredictionRequest) -> CropPredictionResponse:
        warnings: list[str] = []
        assumptions: list[str] = []

        feature_map = {
            "N": req.nitrogen,
            "P": req.phosphorus,
            "K": req.potassium,
            "temperature": req.temperature,
            "humidity": req.humidity,
            "ph": req.ph,
            "rainfall": req.rainfall,
        }
        missing_model_features = [name for name, val in feature_map.items() if val is None]
        if missing_model_features:
            raise ValueError(
                f"Missing required soil/weather inputs ({', '.join(missing_model_features)}); median imputation is disabled."
            )

        used_features: dict[str, float | str | None] = {
            "nitrogen": req.nitrogen,
            "phosphorus": req.phosphorus,
            "potassium": req.potassium,
            "ph": req.ph,
            "moisture": req.moisture,
            "temperature": req.temperature,
            "humidity": req.humidity,
            "rainfall": req.rainfall,
            "soil_type": req.soil_type,
            "season": req.season,
            "location": req.location,
        }

        if self.model_ready:
            return self._predict_with_model(req, feature_map, used_features, assumptions, warnings)
        return self._predict_with_fallback(req, used_features, assumptions, warnings)

    def _predict_with_model(
        self,
        req: CropPredictionRequest,
        feature_map: dict[str, float],
        used_features: dict[str, float | str | None],
        assumptions: list[str],
        warnings: list[str],
    ) -> CropPredictionResponse:
        row_df = pd.DataFrame([{col: float(feature_map[col]) for col in FEATURE_COLUMNS}])
        probs = self.pipeline.predict_proba(row_df)[0]
        classes = list(self.pipeline.classes_)
        ranked_indices = np.argsort(probs)[::-1][: req.top_k]

        meta = self.get_provenance()
        assumptions.append("Assumes NPK values correspond to standard crop recommendation dataset scales.")
        if req.soil_type or req.season or req.moisture is not None:
            assumptions.append(
                "Trained baseline model uses 7 numeric soil/weather features (N, P, K, temperature, humidity, pH, rainfall); soil_type, moisture, and season are shown as context."
            )

        suggestions: list[RankedCropSuggestion] = []
        for idx_pos, class_idx in enumerate(ranked_indices, start=1):
            crop_label = str(classes[class_idx])
            probability = round(float(probs[class_idx]), 4)
            reasons = self._build_feature_reasons(req, crop_label)
            suggestions.append(
                RankedCropSuggestion(
                    crop=crop_label,
                    rank=idx_pos,
                    score=probability,
                    score_type="model_probability",
                    reasons=reasons,
                )
            )

        return CropPredictionResponse(
            recommendations=suggestions,
            model_version=str(meta.get("model_version", "rf-crop-baseline-v1")),
            is_fallback=False,
            dataset_source=str(meta.get("dataset_source", "Trained scikit-learn pipeline")),
            used_features=used_features,
            assumptions=assumptions,
            warnings=warnings,
            disclaimer=ADVISORY_DISCLAIMER,
        )

    def _predict_with_fallback(
        self,
        req: CropPredictionRequest,
        used_features: dict[str, float | str | None],
        assumptions: list[str],
        warnings: list[str],
    ) -> CropPredictionResponse:
        warnings.insert(
            0,
            "No trained ML model artifact found; returning clearly labeled rules-based demo fallback. "
            "Train a model via `python -m app.train --csv <dataset.csv>` to enable ML probabilities.",
        )
        assumptions.append("Rule matching evaluates provided pH, temperature, rainfall, nitrogen, soil type, and season.")
        assumptions.append("Scores are omitted (null) in fallback mode because rule matches are not statistical probabilities.")

        scored: list[tuple[int, CropRuleProfile, list[str]]] = []
        soil_upper = req.soil_type.strip().upper() if req.soil_type else None
        season_upper = req.season.strip().upper() if req.season else None

        for profile in FALLBACK_PROFILES:
            points = 0
            reasons: list[str] = []

            if req.ph is not None:
                if profile.ph_range[0] <= req.ph <= profile.ph_range[1]:
                    points += 2
                    reasons.append(f"pH {req.ph} is within target range ({profile.ph_range[0]}–{profile.ph_range[1]}).")
                else:
                    points -= 1
            if req.temperature is not None:
                if profile.temp_range[0] <= req.temperature <= profile.temp_range[1]:
                    points += 2
                    reasons.append(f"Temperature {req.temperature}°C fits optimal band ({profile.temp_range[0]}–{profile.temp_range[1]}°C).")
                else:
                    points -= 1
            if req.rainfall is not None:
                if profile.rain_range[0] <= req.rainfall <= profile.rain_range[1]:
                    points += 2
                    reasons.append(f"Rainfall {req.rainfall} mm matches crop water profile.")
            if req.nitrogen is not None and req.nitrogen >= profile.n_min:
                points += 1
                reasons.append(f"Nitrogen ({req.nitrogen}) meets minimum guideline (>= {profile.n_min}).")
            if soil_upper and soil_upper in profile.soils:
                points += 2
                reasons.append(f"Compatible with {soil_upper} soil.")
            if season_upper and season_upper in profile.seasons:
                points += 2
                reasons.append(f"Suitable for {season_upper} season.")

            if not reasons:
                reasons.append(profile.note)
            else:
                reasons.append(profile.note)

            scored.append((points, profile, reasons))

        scored.sort(key=lambda item: item[0], reverse=True)
        top_matches = scored[: req.top_k]

        suggestions = [
            RankedCropSuggestion(
                crop=profile.crop,
                rank=idx,
                score=None,
                score_type="rules_rank_only",
                reasons=reasons,
            )
            for idx, (_, profile, reasons) in enumerate(top_matches, start=1)
        ]

        return CropPredictionResponse(
            recommendations=suggestions,
            model_version="rules-crop-fallback-v1",
            is_fallback=True,
            dataset_source="Rules-based agronomic fallback (no ML dataset loaded)",
            used_features=used_features,
            assumptions=assumptions,
            warnings=warnings,
            disclaimer=ADVISORY_DISCLAIMER,
        )

    def _build_feature_reasons(self, req: CropPredictionRequest, crop_label: str) -> list[str]:
        reasons: list[str] = [
            f"Soil profile evaluated: N={req.nitrogen}, P={req.phosphorus}, K={req.potassium}, pH={req.ph}.",
            f"Weather conditions evaluated: temp={req.temperature}°C, humidity={req.humidity}%, rainfall={req.rainfall} mm.",
        ]
        crop_key = crop_label.strip().lower()
        if req.season:
            season_upper = req.season.strip().upper()
            known_seasons = CROP_SEASON_MAP.get(crop_key, ())
            if known_seasons:
                if season_upper in known_seasons:
                    reasons.append(f"Season match: '{crop_label}' fits {season_upper} cultivation.")
                else:
                    reasons.append(
                        f"Season note: '{crop_label}' typically grows in {' / '.join(known_seasons)} rather than {season_upper}."
                    )
        if req.soil_type:
            soil_upper = req.soil_type.strip().upper()
            known_soils = CROP_SOIL_MAP.get(crop_key, ())
            if known_soils:
                if soil_upper in known_soils:
                    reasons.append(f"Soil compatibility: suited for {soil_upper} soil.")
                else:
                    reasons.append(
                        f"Soil note: performs best in {' / '.join(known_soils)} soils (selected: {soil_upper})."
                    )
        return reasons
