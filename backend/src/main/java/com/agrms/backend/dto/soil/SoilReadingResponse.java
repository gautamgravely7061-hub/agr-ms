package com.agrms.backend.dto.soil;

import com.agrms.backend.entity.enums.SoilReadingSource;
import java.math.BigDecimal;
import java.time.Instant;

public record SoilReadingResponse(
        Long id,
        Long soilProfileId,
        BigDecimal ph,
        BigDecimal nitrogenKgHa,
        BigDecimal phosphorusKgHa,
        BigDecimal potassiumKgHa,
        BigDecimal moisturePct,
        SoilReadingSource source,
        String labReference,
        Instant measuredAt,
        String notes) {}
