package com.agrms.backend.dto.soil;

import java.math.BigDecimal;
import java.util.List;

public record PlotSoilOverviewResponse(
        Long plotId,
        String plotName,
        SoilProfileResponse soilProfile,
        SoilReadingResponse latestReading,
        SoilTrendSummary trendSummary,
        List<SoilReadingResponse> readings) {

    public record SoilTrendSummary(
            BigDecimal phDelta,
            BigDecimal nitrogenDelta,
            BigDecimal phosphorusDelta,
            BigDecimal potassiumDelta,
            BigDecimal moistureDelta,
            String comparedToMeasuredAt) {}
}
