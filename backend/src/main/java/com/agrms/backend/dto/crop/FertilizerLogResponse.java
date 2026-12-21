package com.agrms.backend.dto.crop;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record FertilizerLogResponse(
        Long id,
        Long cropId,
        String fertilizerName,
        String npkRatio,
        BigDecimal quantityValue,
        String quantityUnit,
        String applicationMethod,
        LocalDate appliedAt,
        String notes,
        Instant createdAt) {}
