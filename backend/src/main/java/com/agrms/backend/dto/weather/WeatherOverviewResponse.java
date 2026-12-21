package com.agrms.backend.dto.weather;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record WeatherOverviewResponse(
        boolean locationConfigured,
        String locationLabel,
        BigDecimal latitude,
        BigDecimal longitude,
        String providerName,
        String providerStatus,
        String statusMessage,
        boolean staleCacheFallback,
        String unitsNote,
        AlertThresholdConfig thresholds,
        CurrentWeatherDto current,
        List<ForecastDayDto> forecast,
        List<HistoricalSnapshotDto> historicalSnapshots,
        List<WeatherAlertResponse> alerts,
        List<String> climateSuggestions) {

    public record AlertThresholdConfig(
            BigDecimal heavyRainMmPerDay,
            int drySpellConsecutiveDays,
            BigDecimal heatwaveTempC) {}

    public record CurrentWeatherDto(
            BigDecimal tempCurrentC,
            BigDecimal tempMinC,
            BigDecimal tempMaxC,
            BigDecimal humidityPct,
            BigDecimal rainfallMm,
            BigDecimal windSpeedKmh,
            String conditionSummary,
            Instant fetchedAt,
            Instant expiresAt,
            boolean demo) {}

    public record ForecastDayDto(
            LocalDate forecastDate,
            BigDecimal tempMinC,
            BigDecimal tempMaxC,
            BigDecimal rainfallMm,
            String conditionSummary) {}

    public record HistoricalSnapshotDto(
            Long id,
            String providerName,
            BigDecimal tempCurrentC,
            BigDecimal humidityPct,
            BigDecimal rainfallMm,
            String conditionSummary,
            Instant fetchedAt) {}
}
