package com.agrms.backend.dto.soil;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record SoilBenchmarkRequest(
        @NotBlank(message = "Soil type is required")
        @Size(max = 50)
        String soilType,

        String description,

        @Size(max = 40)
        String waterRetentionClass,

        @DecimalMin("0.0") @DecimalMax("14.0") BigDecimal idealPhMin,
        @DecimalMin("0.0") @DecimalMax("14.0") BigDecimal idealPhMax,
        @DecimalMin("0.0") BigDecimal idealNMin,
        @DecimalMin("0.0") BigDecimal idealNMax,
        @DecimalMin("0.0") BigDecimal idealPMin,
        @DecimalMin("0.0") BigDecimal idealPMax,
        @DecimalMin("0.0") BigDecimal idealKMin,
        @DecimalMin("0.0") BigDecimal idealKMax,
        Boolean active) {}
