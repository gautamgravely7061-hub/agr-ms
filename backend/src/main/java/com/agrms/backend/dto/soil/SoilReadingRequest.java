package com.agrms.backend.dto.soil;

import com.agrms.backend.entity.enums.SoilReadingSource;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public record SoilReadingRequest(
        @DecimalMin(value = "0.0", message = "pH must be between 0 and 14")
        @DecimalMax(value = "14.0", message = "pH must be between 0 and 14")
        BigDecimal ph,

        @DecimalMin(value = "0.0", message = "Nitrogen cannot be negative")
        BigDecimal nitrogenKgHa,

        @DecimalMin(value = "0.0", message = "Phosphorus cannot be negative")
        BigDecimal phosphorusKgHa,

        @DecimalMin(value = "0.0", message = "Potassium cannot be negative")
        BigDecimal potassiumKgHa,

        @DecimalMin(value = "0.0", message = "Moisture must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "Moisture must be between 0 and 100")
        BigDecimal moisturePct,

        @NotNull(message = "Reading source is required")
        SoilReadingSource source,

        @Size(max = 120)
        String labReference,

        @NotNull(message = "Measurement timestamp is required")
        Instant measuredAt,

        String notes) {}
