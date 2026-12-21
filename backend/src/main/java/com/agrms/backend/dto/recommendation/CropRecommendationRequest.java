package com.agrms.backend.dto.recommendation;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record CropRecommendationRequest(
        Long plotId,
        @DecimalMin(value = "0.0", message = "Nitrogen cannot be negative")
        @DecimalMax(value = "1000.0", message = "Nitrogen must not exceed 1000 kg/ha")
        Double nitrogen,
        @DecimalMin(value = "0.0", message = "Phosphorus cannot be negative")
        @DecimalMax(value = "1000.0", message = "Phosphorus must not exceed 1000 kg/ha")
        Double phosphorus,
        @DecimalMin(value = "0.0", message = "Potassium cannot be negative")
        @DecimalMax(value = "1000.0", message = "Potassium must not exceed 1000 kg/ha")
        Double potassium,
        @DecimalMin(value = "0.0", message = "Soil pH must be between 0 and 14")
        @DecimalMax(value = "14.0", message = "Soil pH must be between 0 and 14")
        Double ph,
        @DecimalMin(value = "0.0", message = "Soil moisture must be between 0% and 100%")
        @DecimalMax(value = "100.0", message = "Soil moisture must be between 0% and 100%")
        Double moisture,
        @DecimalMin(value = "-20.0", message = "Temperature must be between -20°C and 60°C")
        @DecimalMax(value = "60.0", message = "Temperature must be between -20°C and 60°C")
        Double temperature,
        @DecimalMin(value = "0.0", message = "Humidity must be between 0% and 100%")
        @DecimalMax(value = "100.0", message = "Humidity must be between 0% and 100%")
        Double humidity,
        @DecimalMin(value = "0.0", message = "Rainfall cannot be negative")
        @DecimalMax(value = "5000.0", message = "Rainfall must not exceed 5000 mm")
        Double rainfall,
        @Size(max = 50) String soilType,
        @Size(max = 40) String season,
        @Min(1) @Max(10) Integer topK) {}
