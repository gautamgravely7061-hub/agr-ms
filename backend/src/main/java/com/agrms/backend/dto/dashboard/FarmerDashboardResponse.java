package com.agrms.backend.dto.dashboard;

import com.agrms.backend.entity.enums.CropStatus;
import com.agrms.backend.entity.enums.RecommendationType;
import com.agrms.backend.entity.enums.SoilReadingSource;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record FarmerDashboardResponse(
        String farmerName,
        String district,
        String state,
        boolean locationConfigured,
        long totalPlots,
        long totalCrops,
        long activeCrops,
        long unreadNotifications,
        WeatherSummary weatherSummary,
        SoilStatusSummary latestSoilStatus,
        RecommendationSummary recentRecommendation,
        List<RecentCropSummary> recentCrops) {

    public record WeatherSummary(
            String providerName,
            BigDecimal tempCurrentC,
            BigDecimal tempMinC,
            BigDecimal tempMaxC,
            BigDecimal humidityPct,
            BigDecimal rainfallMm,
            BigDecimal windSpeedKmh,
            String conditionSummary,
            Instant fetchedAt,
            long activeAlertsCount,
            boolean isDemo) {}

    public record SoilStatusSummary(
            String plotName,
            String soilType,
            BigDecimal ph,
            BigDecimal nitrogenKgHa,
            BigDecimal phosphorusKgHa,
            BigDecimal potassiumKgHa,
            BigDecimal moisturePct,
            SoilReadingSource source,
            Instant measuredAt) {}

    public record RecommendationSummary(
            Long id,
            RecommendationType recType,
            String summaryText,
            String modelVersion,
            boolean isFallback,
            String warningsText,
            Instant createdAt) {}

    public record RecentCropSummary(
            Long id,
            String cropName,
            String variety,
            String plotName,
            CropStatus status,
            LocalDate plantingDate) {}
}
