package com.agrms.backend.dto.soil;

import java.math.BigDecimal;
import java.time.Instant;

public record SoilProfileResponse(
        Long id,
        Long plotId,
        String soilType,
        Long soilReferenceId,
        BigDecimal baselineMoisturePct,
        String notes,
        SoilBenchmarkResponse referenceBenchmark,
        Instant updatedAt) {}
