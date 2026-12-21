from __future__ import annotations

from dataclasses import dataclass

from app.schemas import (
    FertilizerRecommendationRequest,
    FertilizerRecommendationResponse,
    IrrigationRecommendationRequest,
    IrrigationRecommendationResponse,
)

FERTILIZER_RULE_VERSION = "rules-fertilizer-v1"
IRRIGATION_RULE_VERSION = "rules-irrigation-v1"

RULE_ADVISORY_DISCLAIMER = (
    "Rules-based decision support only — not certified agronomist advice or a substitute for laboratory soil prescriptions."
)


@dataclass(frozen=True)
class CropNutrientBenchmark:
    n_target_range: tuple[float, float]
    p_target_range: tuple[float, float]
    k_target_range: tuple[float, float]
    ideal_ph_range: tuple[float, float]


# General reference soil-status bands (kg/ha available N-P-K) for common crops.
CROP_BENCHMARKS: dict[str, CropNutrientBenchmark] = {
    "rice": CropNutrientBenchmark((120.0, 200.0), (25.0, 50.0), (140.0, 240.0), (5.5, 7.0)),
    "wheat": CropNutrientBenchmark((120.0, 210.0), (30.0, 55.0), (140.0, 250.0), (6.0, 7.5)),
    "maize": CropNutrientBenchmark((130.0, 220.0), (30.0, 60.0), (150.0, 260.0), (5.8, 7.2)),
    "cotton": CropNutrientBenchmark((100.0, 180.0), (25.0, 50.0), (160.0, 280.0), (6.0, 8.0)),
    "tomato": CropNutrientBenchmark((110.0, 190.0), (35.0, 65.0), (180.0, 300.0), (6.0, 7.0)),
    "chickpea": CropNutrientBenchmark((40.0, 90.0), (25.0, 50.0), (110.0, 200.0), (6.0, 7.5)),
}

SENSITIVE_IRRIGATION_STAGES = {
    "SEEDLING",
    "CROWN_ROOT",
    "FLOWERING",
    "FRUITING",
    "GRAIN_FILLING",
    "POD_FILLING",
}

TAPER_IRRIGATION_STAGES = {"MATURITY", "RIPENING", "HARVEST", "HARVEST_READY"}


def recommend_fertilizer(req: FertilizerRecommendationRequest) -> FertilizerRecommendationResponse:
    crop_key = req.crop_name.strip().lower()
    benchmark = CROP_BENCHMARKS.get(crop_key)
    stage_upper = req.growth_stage.strip().upper() if req.growth_stage else None

    warnings: list[str] = []
    assumptions: list[str] = [
        "Evaluated using deterministic reference rules (rules-fertilizer-v1), not a trained ML dosage model.",
        "Soil N, P, K values are assumed to be in kg/ha available macronutrients.",
    ]
    suggested_actions: list[str] = []

    used_inputs: dict[str, float | str | None] = {
        "crop_name": req.crop_name.strip(),
        "growth_stage": req.growth_stage,
        "soil_type": req.soil_type,
        "nitrogen": req.nitrogen,
        "phosphorus": req.phosphorus,
        "potassium": req.potassium,
        "ph": req.ph,
        "soil_moisture": req.soil_moisture,
    }
    units = {
        "nitrogen": "kg/ha",
        "phosphorus": "kg/ha",
        "potassium": "kg/ha",
        "ph": "pH scale (0-14)",
        "soil_moisture": "%",
    }

    if benchmark is None:
        warnings.append(
            f"Crop-specific NPK targets for '{req.crop_name.strip()}' are not present in the local rule table; "
            "precise fertilizer dosage is omitted to avoid inventing unverified agronomic numbers."
        )
        nutrient_gaps = {
            "nitrogen": "UNKNOWN" if req.nitrogen is None else "UNBENCHMARKED",
            "phosphorus": "UNKNOWN" if req.phosphorus is None else "UNBENCHMARKED",
            "potassium": "UNKNOWN" if req.potassium is None else "UNBENCHMARKED",
        }
        suggested_actions.append(
            "Verify crop-specific NPK targets with a local agricultural extension guide or soil lab before applying synthetic fertilizers."
        )
    else:
        assumptions.append(
            f"Reference bands for {crop_key}: N {benchmark.n_target_range[0]}–{benchmark.n_target_range[1]} kg/ha, "
            f"P {benchmark.p_target_range[0]}–{benchmark.p_target_range[1]} kg/ha, "
            f"K {benchmark.k_target_range[0]}–{benchmark.k_target_range[1]} kg/ha."
        )
        nutrient_gaps = {
            "nitrogen": _classify_nutrient("Nitrogen", req.nitrogen, benchmark.n_target_range, warnings),
            "phosphorus": _classify_nutrient("Phosphorus", req.phosphorus, benchmark.p_target_range, warnings),
            "potassium": _classify_nutrient("Potassium", req.potassium, benchmark.k_target_range, warnings),
        }

        if nutrient_gaps["nitrogen"] == "LOW":
            if stage_upper in TAPER_IRRIGATION_STAGES:
                suggested_actions.append(
                    "Nitrogen is below reference band, but the crop is near maturity/harvest — avoid late nitrogen application."
                )
            else:
                suggested_actions.append(
                    "Nitrogen is below the reference soil band; plan split nitrogen application aligned with active vegetative growth and adequate moisture."
                )
        elif nutrient_gaps["nitrogen"] == "HIGH":
            suggested_actions.append(
                "Nitrogen is already above the reference band; hold nitrogen top-dressing to prevent lodging, pest attraction, or runoff."
            )

        if nutrient_gaps["phosphorus"] == "LOW":
            suggested_actions.append(
                "Phosphorus is below reference band; consider basal phosphorus support or phosphate-solubilizing biofertilizer."
            )
        if nutrient_gaps["potassium"] == "LOW":
            suggested_actions.append(
                "Potassium is below reference band; consider potash support especially ahead of flowering or grain/fruit filling."
            )

    if req.growth_stage is None or not req.growth_stage.strip():
        warnings.append("Growth stage was not specified; timing guidance is general.")

    ph_guidance: str | None = None
    if req.ph is None:
        warnings.append("Soil pH was not provided; nutrient availability and lime/gypsum needs cannot be checked.")
    else:
        if req.ph < 5.5:
            ph_guidance = (
                f"Soil pH ({req.ph}) is acidic (< 5.5), which can lock out phosphorus. "
                "Consider soil liming assessment before increasing synthetic fertilizer rates."
            )
        elif req.ph > 8.0:
            ph_guidance = (
                f"Soil pH ({req.ph}) is alkaline (> 8.0), which can limit phosphorus and micronutrient uptake. "
                "Consider organic matter/compost or gypsum evaluation with a local soil lab."
            )
        else:
            ph_guidance = f"Soil pH ({req.ph}) is in a generally favorable range for macronutrient availability."

    if req.soil_moisture is not None and req.soil_moisture < 20.0:
        warnings.append(
            f"Soil moisture is low ({req.soil_moisture}%); avoid dry-soil surface fertilizer broadcasting without follow-up irrigation."
        )

    if not suggested_actions:
        if any(gap == "UNKNOWN" for gap in nutrient_gaps.values()):
            suggested_actions.append(
                "Complete missing soil NPK test readings before deciding on fertilizer applications."
            )
        else:
            suggested_actions.append(
                "Measured NPK levels appear adequate relative to reference bands; maintain routine organic matter and stage monitoring."
            )

    explanation = (
        f"Rules-based nutrient assessment for {req.crop_name.strip()} evaluated available soil test inputs "
        f"(N={_fmt_val(req.nitrogen)}, P={_fmt_val(req.phosphorus)}, K={_fmt_val(req.potassium)}, pH={_fmt_val(req.ph)})."
    )

    return FertilizerRecommendationResponse(
        crop_name=req.crop_name.strip(),
        is_rules_based=True,
        rule_version=FERTILIZER_RULE_VERSION,
        units=units,
        used_inputs=used_inputs,
        nutrient_gaps=nutrient_gaps,
        suggested_actions=suggested_actions,
        ph_guidance=ph_guidance,
        assumptions=assumptions,
        warnings=warnings,
        explanation=explanation,
        disclaimer=RULE_ADVISORY_DISCLAIMER,
    )


def recommend_irrigation(req: IrrigationRecommendationRequest) -> IrrigationRecommendationResponse:
    stage_upper = req.growth_stage.strip().upper() if req.growth_stage else None
    soil_upper = req.soil_type.strip().upper() if req.soil_type else None

    warnings: list[str] = []
    rationale: list[str] = []
    assumptions: list[str] = [
        "Evaluated using deterministic irrigation decision rules (rules-irrigation-v1), not a soil-water balance sensor model.",
        "Assumes root-zone soil moisture (%) is measured on a 0–100% scale and forecast_rain_mm covers the next 24–48 hours.",
    ]

    used_inputs: dict[str, float | str | None] = {
        "crop_name": req.crop_name.strip(),
        "growth_stage": req.growth_stage,
        "soil_type": req.soil_type,
        "soil_moisture": req.soil_moisture,
        "temperature": req.temperature,
        "humidity": req.humidity,
        "forecast_rain_mm": req.forecast_rain_mm,
        "forecast_max_temp_c": req.forecast_max_temp_c,
    }

    if req.soil_moisture is None:
        warnings.append("Root-zone soil moisture was not provided; verify topsoil/root-zone moisture manually before watering.")
    if req.forecast_rain_mm is None:
        warnings.append("Forecast rainfall was not provided; check local forecast before scheduling irrigation.")
    if req.temperature is None and req.forecast_max_temp_c is None:
        warnings.append("Ambient/forecast temperature was not provided; evapotranspiration stress could not be assessed.")

    if req.soil_moisture is None and req.forecast_rain_mm is None:
        return IrrigationRecommendationResponse(
            crop_name=req.crop_name.strip(),
            action="MONITOR",
            urgency="LOW",
            is_rules_based=True,
            rule_version=IRRIGATION_RULE_VERSION,
            schedule_note="Insufficient moisture and forecast data — inspect field manually before irrigating.",
            used_inputs=used_inputs,
            rationale=["Both soil moisture and forecast rainfall are missing; avoiding an unverified irrigation trigger."],
            assumptions=assumptions,
            warnings=warnings,
            explanation="Cannot recommend watering or holding without soil moisture or rainfall forecast inputs.",
            disclaimer=RULE_ADVISORY_DISCLAIMER,
        )

    effective_temp = req.forecast_max_temp_c if req.forecast_max_temp_c is not None else req.temperature
    low_moisture_threshold = 30.0
    if stage_upper in SENSITIVE_IRRIGATION_STAGES:
        low_moisture_threshold = 38.0
        rationale.append(f"Growth stage '{stage_upper}' is water-sensitive; using elevated moisture threshold ({low_moisture_threshold}%).")
    if soil_upper == "SANDY":
        low_moisture_threshold += 5.0
        rationale.append("Sandy soil drains rapidly; lighter, more frequent irrigation threshold applied.")
    elif soil_upper == "BLACK":
        low_moisture_threshold -= 4.0
        rationale.append("Black clay-rich soil retains moisture longer; lower irrigation trigger threshold applied.")

    action = "MONITOR"
    urgency = "LOW"
    schedule_note = "Continue routine soil moisture checks over the next 24–48 hours."

    # 1. Heavy / significant forecasted rainfall takes precedence to prevent waterlogging
    if req.forecast_rain_mm is not None and req.forecast_rain_mm >= 15.0:
        action = "HOLD"
        urgency = "LOW"
        schedule_note = "Hold scheduled irrigation and inspect field drainage ahead of expected rainfall."
        rationale.append(f"Forecast rainfall ({req.forecast_rain_mm} mm) is substantial (>= 15 mm); holding irrigation avoids waterlogging and nutrient leaching.")
    elif req.soil_moisture is not None and req.soil_moisture >= 70.0:
        action = "HOLD"
        urgency = "LOW"
        schedule_note = "Hold irrigation — root-zone moisture is already high (>= 70%)."
        rationale.append(f"Current soil moisture ({req.soil_moisture}%) is high; additional watering risks root oxygen stress.")
    elif stage_upper in TAPER_IRRIGATION_STAGES and (req.soil_moisture is None or req.soil_moisture >= 20.0):
        action = "HOLD"
        urgency = "LOW"
        schedule_note = "Taper/hold irrigation as crop approaches maturity or harvest."
        rationale.append(f"Crop stage '{stage_upper}' typically requires reduced watering unless severe wilting occurs.")
    elif req.soil_moisture is not None and req.soil_moisture < low_moisture_threshold:
        if req.forecast_rain_mm is not None and req.forecast_rain_mm >= 6.0 and req.soil_moisture >= 18.0:
            action = "MONITOR"
            urgency = "MODERATE"
            schedule_note = "Moderate rain forecasted (6–15 mm); monitor field moisture before irrigating."
            rationale.append(f"Soil moisture ({req.soil_moisture}%) is below {low_moisture_threshold}%, but {req.forecast_rain_mm} mm rain is expected.")
        else:
            action = "IRRIGATE"
            urgency = "HIGH" if req.soil_moisture < 20.0 else "MODERATE"
            timing = (
                "early morning or late evening to reduce evaporation losses"
                if effective_temp is not None and effective_temp >= 33.0
                else "during cool morning hours"
            )
            schedule_note = f"Irrigate {timing}; avoid over-saturation."
            rationale.append(f"Soil moisture ({req.soil_moisture}%) is below target threshold ({low_moisture_threshold}%).")
    else:
        if effective_temp is not None and effective_temp >= 36.0:
            action = "MONITOR"
            urgency = "MODERATE"
            schedule_note = "High temperature forecasted (>= 36 °C); check crop canopy and topsoil moisture closely."
            rationale.append(f"Elevated temperature ({effective_temp} °C) increases evapotranspiration demand.")
        else:
            rationale.append("Soil moisture and forecast rainfall appear within moderate operating bounds.")

    explanation = (
        f"Irrigation advisory for {req.crop_name.strip()} recommends '{action}' "
        f"(urgency: {urgency}) based on moisture={_fmt_val(req.soil_moisture, '%')}, "
        f"forecast_rain={_fmt_val(req.forecast_rain_mm, ' mm')}, and temp={_fmt_val(effective_temp, ' °C')}."
    )

    return IrrigationRecommendationResponse(
        crop_name=req.crop_name.strip(),
        action=action,  # type: ignore[arg-type]
        urgency=urgency,  # type: ignore[arg-type]
        is_rules_based=True,
        rule_version=IRRIGATION_RULE_VERSION,
        schedule_note=schedule_note,
        used_inputs=used_inputs,
        rationale=rationale,
        assumptions=assumptions,
        warnings=warnings,
        explanation=explanation,
        disclaimer=RULE_ADVISORY_DISCLAIMER,
    )


def _classify_nutrient(
    label: str, value: float | None, target_range: tuple[float, float], warnings: list[str]
) -> str:
    if value is None:
        warnings.append(f"{label} soil test value is missing; cannot assess deficit or surplus.")
        return "UNKNOWN"
    if value < target_range[0]:
        return "LOW"
    if value > target_range[1]:
        return "HIGH"
    return "ADEQUATE"


def _fmt_val(val: float | None, suffix: str = "") -> str:
    return f"{val}{suffix}" if val is not None else "missing"
