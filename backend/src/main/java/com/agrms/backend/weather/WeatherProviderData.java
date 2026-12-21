package com.agrms.backend.weather;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record WeatherProviderData(
        String providerName,
        String resolvedTimezone,
        CurrentConditions current,
        List<DailyForecast> dailyForecasts,
        String rawPayloadJson) {

    public record CurrentConditions(
            BigDecimal tempCurrentC,
            BigDecimal humidityPct,
            BigDecimal rainfallMm,
            BigDecimal windSpeedKmh,
            String conditionSummary) {}

    public record DailyForecast(
            LocalDate forecastDate,
            BigDecimal tempMinC,
            BigDecimal tempMaxC,
            BigDecimal rainfallMm,
            String conditionSummary) {}
}
