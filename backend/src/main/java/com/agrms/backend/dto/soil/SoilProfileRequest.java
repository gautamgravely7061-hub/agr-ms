package com.agrms.backend.dto.soil;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record SoilProfileRequest(
        @NotBlank(message = "Soil type is required")
        @Size(max = 50)
        String soilType,

        Long soilReferenceId,

        @DecimalMin(value = "0.0", message = "Baseline moisture must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "Baseline moisture must be between 0 and 100")
        BigDecimal baselineMoisturePct,

        String notes) {}
