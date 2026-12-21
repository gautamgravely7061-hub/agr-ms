package com.agrms.backend.dto.recommendation;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public record IrrigationRecommendationApiRequest(
        Long plotId,
        Long cropId,
        @Size(max = 120) String cropName,
        @Size(max = 60) String growthStage,
        @Size(max = 50) String soilType,
        @DecimalMin(value = "0.0") @DecimalMax(value = "100.0") Double soilMoisture,
        @DecimalMin(value = "-20.0") @DecimalMax(value = "60.0") Double temperature,
        @DecimalMin(value = "0.0") @DecimalMax(value = "100.0") Double humidity,
        @DecimalMin(value = "0.0") Double forecastRainMm,
        @DecimalMin(value = "-20.0") @DecimalMax(value = "60.0") Double forecastMaxTempC) {}
