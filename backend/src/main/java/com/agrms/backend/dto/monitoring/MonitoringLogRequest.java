package com.agrms.backend.dto.monitoring;

import com.agrms.backend.entity.enums.HealthStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public record MonitoringLogRequest(
        @Size(max = 60)
        String growthStage,

        @NotNull(message = "Health status is required")
        HealthStatus healthStatus,

        Long diseaseRefId,

        @Size(max = 150)
        String diseaseObserved,

        @Size(max = 150)
        String pestObserved,

        @DecimalMin(value = "0.0", message = "Soil moisture must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "Soil moisture must be between 0 and 100")
        BigDecimal soilMoisturePct,

        String actionTaken,

        @NotNull(message = "Observation timestamp is required")
        Instant observedAt,

        String notes) {}
