package com.agrms.backend.dto.monitoring;

import com.agrms.backend.entity.enums.HealthStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record MonitoringLogResponse(
        Long id,
        Long cropId,
        String cropName,
        String growthStage,
        HealthStatus healthStatus,
        Long diseaseRefId,
        String diseaseRefName,
        String diseaseObserved,
        String pestObserved,
        BigDecimal soilMoisturePct,
        String actionTaken,
        Instant observedAt,
        String notes,
        List<CropImageResponse> images,
        Instant createdAt) {}
