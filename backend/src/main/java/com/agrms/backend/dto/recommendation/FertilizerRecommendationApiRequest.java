package com.agrms.backend.dto.recommendation;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public record FertilizerRecommendationApiRequest(
        Long plotId,
        Long cropId,
        @Size(max = 120) String cropName,
        @Size(max = 60) String growthStage,
        @Size(max = 50) String soilType,
        @DecimalMin(value = "0.0", message = "Nitrogen cannot be negative") Double nitrogen,
        @DecimalMin(value = "0.0", message = "Phosphorus cannot be negative") Double phosphorus,
        @DecimalMin(value = "0.0", message = "Potassium cannot be negative") Double potassium,
        @DecimalMin(value = "0.0", message = "pH must be between 0 and 14")
        @DecimalMax(value = "14.0", message = "pH must be between 0 and 14")
        Double ph,
        @DecimalMin(value = "0.0") @DecimalMax(value = "100.0") Double soilMoisture) {}
