package com.agrms.backend.ml;

import java.util.List;
import java.util.Map;

public interface MlServiceClient {

    MlCropResponse predictCrop(MlCropRequest request);

    MlFertilizerResponse recommendFertilizer(MlFertilizerRequest request);

    MlIrrigationResponse recommendIrrigation(MlIrrigationRequest request);

    record MlCropRequest(
            Double nitrogen,
            Double phosphorus,
            Double potassium,
            Double ph,
            Double moisture,
            Double temperature,
            Double humidity,
            Double rainfall,
            String soil_type,
            String season,
            String location,
            int top_k) {}

    record MlCropSuggestion(
            String crop,
            int rank,
            Double score,
            String score_type,
            List<String> reasons) {}

    record MlCropResponse(
            List<MlCropSuggestion> recommendations,
            String model_version,
            boolean is_fallback,
            String dataset_source,
            Map<String, Object> used_features,
            List<String> assumptions,
            List<String> warnings,
            String disclaimer) {}

    record MlFertilizerRequest(
            String crop_name,
            String growth_stage,
            String soil_type,
            Double nitrogen,
            Double phosphorus,
            Double potassium,
            Double ph,
            Double soil_moisture) {}

    record MlFertilizerResponse(
            String crop_name,
            boolean is_rules_based,
            String rule_version,
            Map<String, String> units,
            Map<String, Object> used_inputs,
            Map<String, String> nutrient_gaps,
            List<String> suggested_actions,
            String ph_guidance,
            List<String> assumptions,
            List<String> warnings,
            String explanation,
            String disclaimer) {}

    record MlIrrigationRequest(
            String crop_name,
            String growth_stage,
            String soil_type,
            Double soil_moisture,
            Double temperature,
            Double humidity,
            Double forecast_rain_mm,
            Double forecast_max_temp_c) {}

    record MlIrrigationResponse(
            String crop_name,
            String action,
            String urgency,
            boolean is_rules_based,
            String rule_version,
            String schedule_note,
            Map<String, Object> used_inputs,
            List<String> rationale,
            List<String> assumptions,
            List<String> warnings,
            String explanation,
            String disclaimer) {}
}
