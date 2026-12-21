package com.agrms.backend.dto.plot;

import com.agrms.backend.entity.enums.AreaUnit;
import java.math.BigDecimal;
import java.time.Instant;

public record FarmPlotResponse(
        Long id,
        String plotName,
        BigDecimal areaValue,
        AreaUnit areaUnit,
        BigDecimal latitude,
        BigDecimal longitude,
        String irrigationSource,
        String notes,
        Instant createdAt,
        Instant updatedAt) {}
