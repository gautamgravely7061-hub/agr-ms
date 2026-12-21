package com.agrms.backend.dto.soil;

import java.math.BigDecimal;

public record SoilBenchmarkResponse(
        Long id,
        String soilType,
        String description,
        String waterRetentionClass,
        BigDecimal idealPhMin,
        BigDecimal idealPhMax,
        BigDecimal idealNMin,
        BigDecimal idealNMax,
        BigDecimal idealPMin,
        BigDecimal idealPMax,
        BigDecimal idealKMin,
        BigDecimal idealKMax,
        boolean active) {}
