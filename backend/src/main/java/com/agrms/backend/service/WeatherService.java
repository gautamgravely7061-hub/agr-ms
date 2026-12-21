package com.agrms.backend.service;

import com.agrms.backend.dto.weather.WeatherAlertResponse;
import com.agrms.backend.dto.weather.WeatherOverviewResponse;
import com.agrms.backend.dto.weather.WeatherOverviewResponse.*;
import com.agrms.backend.entity.*;
import com.agrms.backend.entity.enums.*;
import com.agrms.backend.exception.ResourceNotFoundException;
import com.agrms.backend.exception.WeatherProviderUnavailableException;
import com.agrms.backend.repository.*;
import com.agrms.backend.weather.WeatherProvider;
import com.agrms.backend.weather.WeatherProviderData;
import com.agrms.backend.weather.WeatherProviderData.DailyForecast;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WeatherService {

    private static final String UNITS_NOTE =
            "Metric units: temperature °C, humidity %, precipitation mm, wind km/h. Timestamps stored in UTC; daily dates aligned to farm local timezone.";

    private final FarmerProfileRepository farmerProfileRepository;
    private final FarmPlotRepository farmPlotRepository;
    private final WeatherSnapshotRepository snapshotRepository;
    private final WeatherAlertRepository alertRepository;
    private final NotificationRepository notificationRepository;
    private final WeatherProvider weatherProvider;
    private final long cacheTtlMinutes;
    private final BigDecimal heavyRainMmThreshold;
    private final int drySpellDaysThreshold;
    private final BigDecimal heatwaveTempCThreshold;

    public WeatherService(
            FarmerProfileRepository farmerProfileRepository,
            FarmPlotRepository farmPlotRepository,
            WeatherSnapshotRepository snapshotRepository,
            WeatherAlertRepository alertRepository,
            NotificationRepository notificationRepository,
            WeatherProvider weatherProvider,
            @Value("${app.weather.cache-ttl-minutes:20}") long cacheTtlMinutes,
            @Value("${app.weather.alerts.heavy-rain-mm:50.0}") BigDecimal heavyRainMmThreshold,
            @Value("${app.weather.alerts.dry-spell-days:5}") int drySpellDaysThreshold,
            @Value("${app.weather.alerts.heatwave-temp-c:40.0}") BigDecimal heatwaveTempCThreshold) {
        this.farmerProfileRepository = farmerProfileRepository;
        this.farmPlotRepository = farmPlotRepository;
        this.snapshotRepository = snapshotRepository;
        this.alertRepository = alertRepository;
        this.notificationRepository = notificationRepository;
        this.weatherProvider = weatherProvider;
        this.cacheTtlMinutes = Math.max(1, cacheTtlMinutes);
        this.heavyRainMmThreshold = heavyRainMmThreshold;
        this.drySpellDaysThreshold = Math.max(2, drySpellDaysThreshold);
        this.heatwaveTempCThreshold = heatwaveTempCThreshold;
    }

    @Transactional
    public WeatherOverviewResponse getOverview(Long userId, Long plotId, boolean forceRefresh) {
        FarmerProfileEntity farmer = farmerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer profile not found."));

        ResolvedLocation location = resolveLocation(farmer, plotId, userId);
        AlertThresholdConfig thresholdConfig = new AlertThresholdConfig(
                heavyRainMmThreshold, drySpellDaysThreshold, heatwaveTempCThreshold);

        if (location.latitude() == null || location.longitude() == null) {
            return new WeatherOverviewResponse(
                    false,
                    location.label(),
                    null,
                    null,
                    weatherProvider.providerName(),
                    "LOCATION_REQUIRED",
                    "Set latitude and longitude in your Farmer Profile (or selected plot) to fetch local weather.",
                    false,
                    UNITS_NOTE,
                    thresholdConfig,
                    null,
                    List.of(),
                    loadHistory(farmer.getId()),
                    listAlerts(userId),
                    List.of("Add farm coordinates in My Profile to enable local weather and climate advisories."));
        }

        Instant now = Instant.now();
        if (!forceRefresh) {
            WeatherSnapshotEntity cachedCurrent = snapshotRepository
                    .findTopByFarmerIdAndSnapshotTypeAndExpiresAtAfterOrderByFetchedAtDesc(
                            farmer.getId(), SnapshotType.CURRENT, now)
                    .filter(s -> coordsMatch(s, location.latitude(), location.longitude()))
                    .orElse(null);

            if (cachedCurrent != null) {
                List<WeatherSnapshotEntity> cachedForecast = snapshotRepository
                        .findByFarmerIdAndSnapshotTypeAndExpiresAtAfterOrderByForecastDateAsc(
                                farmer.getId(), SnapshotType.DAILY_FORECAST, now);

                CurrentWeatherDto currentDto = toCurrentDto(cachedCurrent);
                List<ForecastDayDto> forecastDtos = cachedForecast.stream().map(this::toForecastDto).toList();
                return new WeatherOverviewResponse(
                        true,
                        location.label(),
                        location.latitude(),
                        location.longitude(),
                        cachedCurrent.getProviderName(),
                        "CACHED",
                        "Showing cached weather data within TTL (" + cacheTtlMinutes + " min).",
                        false,
                        UNITS_NOTE,
                        thresholdConfig,
                        currentDto,
                        forecastDtos,
                        loadHistory(farmer.getId()),
                        listAlerts(userId),
                        buildClimateSuggestions(currentDto, forecastDtos));
            }
        }

        try {
            WeatherProviderData live = weatherProvider.fetchWeather(location.latitude(), location.longitude());
            Instant expiresAt = now.plus(cacheTtlMinutes, ChronoUnit.MINUTES);

            WeatherSnapshotEntity savedCurrent = saveCurrentSnapshot(farmer, location, live, now, expiresAt);
            List<WeatherSnapshotEntity> savedForecast = saveForecastSnapshots(farmer, location, live, now, expiresAt);
            evaluateAlerts(farmer, live, now);

            CurrentWeatherDto currentDto = toCurrentDto(savedCurrent);
            List<ForecastDayDto> forecastDtos = savedForecast.stream().map(this::toForecastDto).toList();

            return new WeatherOverviewResponse(
                    true,
                    location.label(),
                    location.latitude(),
                    location.longitude(),
                    live.providerName(),
                    "LIVE",
                    "Live meteorological data fetched from " + live.providerName() + ".",
                    false,
                    UNITS_NOTE,
                    thresholdConfig,
                    currentDto,
                    forecastDtos,
                    loadHistory(farmer.getId()),
                    listAlerts(userId),
                    buildClimateSuggestions(currentDto, forecastDtos));
        } catch (WeatherProviderUnavailableException ex) {
            WeatherSnapshotEntity fallbackCurrent = snapshotRepository
                    .findTopByFarmerIdAndSnapshotTypeOrderByFetchedAtDesc(farmer.getId(), SnapshotType.CURRENT)
                    .orElse(null);
            List<WeatherSnapshotEntity> fallbackForecast = snapshotRepository
                    .findTop7ByFarmerIdAndSnapshotTypeOrderByForecastDateAsc(
                            farmer.getId(), SnapshotType.DAILY_FORECAST);

            if (fallbackCurrent != null) {
                CurrentWeatherDto currentDto = toCurrentDto(fallbackCurrent);
                List<ForecastDayDto> forecastDtos = fallbackForecast.stream().map(this::toForecastDto).toList();
                return new WeatherOverviewResponse(
                        true,
                        location.label(),
                        location.latitude(),
                        location.longitude(),
                        fallbackCurrent.getProviderName(),
                        "UNAVAILABLE_USING_CACHE",
                        "Live weather service is currently unavailable (" + ex.getMessage() + "). Showing last recorded snapshot.",
                        true,
                        UNITS_NOTE,
                        thresholdConfig,
                        currentDto,
                        forecastDtos,
                        loadHistory(farmer.getId()),
                        listAlerts(userId),
                        buildClimateSuggestions(currentDto, forecastDtos));
            }

            return new WeatherOverviewResponse(
                    true,
                    location.label(),
                    location.latitude(),
                    location.longitude(),
                    weatherProvider.providerName(),
                    "UNAVAILABLE_NO_CACHE",
                    "Live weather service is currently unavailable (" + ex.getMessage() + ") and no cached snapshot exists yet.",
                    false,
                    UNITS_NOTE,
                    thresholdConfig,
                    null,
                    List.of(),
                    loadHistory(farmer.getId()),
                    listAlerts(userId),
                    List.of("Weather provider is temporarily unavailable. Check local field moisture manually before irrigating or spraying."));
        }
    }

    @Transactional(readOnly = true)
    public List<WeatherAlertResponse> listAlerts(Long userId) {
        FarmerProfileEntity farmer = farmerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer profile not found."));
        return alertRepository.findByFarmerIdOrderByValidFromDescCreatedAtDesc(farmer.getId())
                .stream()
                .map(this::toAlertResponse)
                .toList();
    }

    @Transactional
    public WeatherAlertResponse acknowledgeAlert(Long userId, Long alertId) {
        WeatherAlertEntity alert = alertRepository.findByIdAndFarmerUserId(alertId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Weather alert not found."));
        if (alert.getAcknowledgedAt() == null) {
            alert.setAcknowledgedAt(Instant.now());
            alert = alertRepository.save(alert);
        }
        return toAlertResponse(alert);
    }

    private ResolvedLocation resolveLocation(FarmerProfileEntity farmer, Long plotId, Long userId) {
        if (plotId != null) {
            FarmPlotEntity plot = farmPlotRepository.findByIdAndFarmerUserId(plotId, userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Farm plot not found."));
            BigDecimal lat = plot.getLatitude() != null ? plot.getLatitude() : farmer.getLatitude();
            BigDecimal lon = plot.getLongitude() != null ? plot.getLongitude() : farmer.getLongitude();
            return new ResolvedLocation(plot.getPlotName(), lat, lon);
        }
        String label = (farmer.getDistrict() != null || farmer.getState() != null)
                ? String.join(", ", List.of(
                        farmer.getDistrict() != null ? farmer.getDistrict() : "",
                        farmer.getState() != null ? farmer.getState() : "")
                        .stream().filter(s -> !s.isBlank()).toList())
                : "Farm Location";
        return new ResolvedLocation(label, farmer.getLatitude(), farmer.getLongitude());
    }

    private boolean coordsMatch(WeatherSnapshotEntity snap, BigDecimal lat, BigDecimal lon) {
        return snap.getLatitude() != null
                && snap.getLongitude() != null
                && snap.getLatitude().compareTo(lat) == 0
                && snap.getLongitude().compareTo(lon) == 0;
    }

    private WeatherSnapshotEntity saveCurrentSnapshot(
            FarmerProfileEntity farmer,
            ResolvedLocation location,
            WeatherProviderData data,
            Instant now,
            Instant expiresAt) {
        DailyForecast today = data.dailyForecasts().isEmpty() ? null : data.dailyForecasts().get(0);
        WeatherSnapshotEntity entity = new WeatherSnapshotEntity();
        entity.setFarmer(farmer);
        entity.setLatitude(location.latitude());
        entity.setLongitude(location.longitude());
        entity.setProviderName(data.providerName());
        entity.setSnapshotType(SnapshotType.CURRENT);
        entity.setForecastDate(today != null ? today.forecastDate() : LocalDate.now());
        entity.setTempCurrentC(data.current().tempCurrentC());
        entity.setTempMinC(today != null ? today.tempMinC() : null);
        entity.setTempMaxC(today != null ? today.tempMaxC() : null);
        entity.setHumidityPct(data.current().humidityPct());
        entity.setRainfallMm(data.current().rainfallMm());
        entity.setWindSpeedKmh(data.current().windSpeedKmh());
        entity.setConditionSummary(data.current().conditionSummary());
        entity.setRawPayloadJson(data.rawPayloadJson());
        entity.setFetchedAt(now);
        entity.setExpiresAt(expiresAt);
        return snapshotRepository.save(entity);
    }

    private List<WeatherSnapshotEntity> saveForecastSnapshots(
            FarmerProfileEntity farmer,
            ResolvedLocation location,
            WeatherProviderData data,
            Instant now,
            Instant expiresAt) {
        snapshotRepository.deleteByFarmerIdAndSnapshotType(farmer.getId(), SnapshotType.DAILY_FORECAST);
        List<WeatherSnapshotEntity> entities = new ArrayList<>();
        for (DailyForecast day : data.dailyForecasts()) {
            WeatherSnapshotEntity entity = new WeatherSnapshotEntity();
            entity.setFarmer(farmer);
            entity.setLatitude(location.latitude());
            entity.setLongitude(location.longitude());
            entity.setProviderName(data.providerName());
            entity.setSnapshotType(SnapshotType.DAILY_FORECAST);
            entity.setForecastDate(day.forecastDate());
            entity.setTempMinC(day.tempMinC());
            entity.setTempMaxC(day.tempMaxC());
            entity.setRainfallMm(day.rainfallMm());
            entity.setConditionSummary(day.conditionSummary());
            entity.setFetchedAt(now);
            entity.setExpiresAt(expiresAt);
            entities.add(entity);
        }
        return snapshotRepository.saveAll(entities);
    }

    private void evaluateAlerts(FarmerProfileEntity farmer, WeatherProviderData data, Instant now) {
        Instant validUntil = now.plus(24, ChronoUnit.HOURS);

        // 1. Heavy Rainfall check
        DailyForecast heavyDay = data.dailyForecasts().stream()
                .filter(d -> d.rainfallMm() != null && d.rainfallMm().compareTo(heavyRainMmThreshold) >= 0)
                .findFirst()
                .orElse(null);
        if (heavyDay != null
                && !alertRepository.existsByFarmerIdAndAlertTypeAndAcknowledgedAtIsNullAndValidUntilAfter(
                        farmer.getId(), WeatherAlertType.HEAVY_RAIN, now)) {
            AlertSeverity severity = heavyDay.rainfallMm().compareTo(heavyRainMmThreshold.multiply(BigDecimal.valueOf(2))) >= 0
                    ? AlertSeverity.CRITICAL
                    : AlertSeverity.WARNING;
            createAlertAndNotification(
                    farmer,
                    WeatherAlertType.HEAVY_RAIN,
                    severity,
                    "Heavy Rainfall Forecast (" + heavyDay.forecastDate() + ")",
                    "Forecasted precipitation of " + heavyDay.rainfallMm() + " mm exceeds configured threshold ("
                            + heavyRainMmThreshold + " mm/day). Inspect field drainage and postpone spraying.",
                    "Threshold >= " + heavyRainMmThreshold + " mm/day (decision support only)",
                    now,
                    validUntil,
                    "wx-heavy-rain-" + farmer.getId() + "-" + heavyDay.forecastDate());
        }

        // 2. Dry Spell / Drought check
        int consecutiveDryDays = 0;
        int maxConsecutiveDry = 0;
        for (DailyForecast day : data.dailyForecasts()) {
            if (day.rainfallMm() == null || day.rainfallMm().compareTo(BigDecimal.ONE) < 0) {
                consecutiveDryDays++;
                maxConsecutiveDry = Math.max(maxConsecutiveDry, consecutiveDryDays);
            } else {
                consecutiveDryDays = 0;
            }
        }
        if (maxConsecutiveDry >= drySpellDaysThreshold
                && !alertRepository.existsByFarmerIdAndAlertTypeAndAcknowledgedAtIsNullAndValidUntilAfter(
                        farmer.getId(), WeatherAlertType.DROUGHT, now)) {
            createAlertAndNotification(
                    farmer,
                    WeatherAlertType.DROUGHT,
                    AlertSeverity.WARNING,
                    "Extended Dry Spell Forecast (" + maxConsecutiveDry + " dry days)",
                    "Forecast shows " + maxConsecutiveDry + " consecutive days with minimal rainfall (< 1 mm). "
                            + "Plan water conservation, mulching, or supplemental irrigation.",
                    "Threshold >= " + drySpellDaysThreshold + " consecutive dry days (decision support only)",
                    now,
                    validUntil,
                    "wx-dry-spell-" + farmer.getId() + "-" + LocalDate.now());
        }

        // 3. Heatwave check
        DailyForecast hotDay = data.dailyForecasts().stream()
                .filter(d -> d.tempMaxC() != null && d.tempMaxC().compareTo(heatwaveTempCThreshold) >= 0)
                .findFirst()
                .orElse(null);
        if (hotDay != null
                && !alertRepository.existsByFarmerIdAndAlertTypeAndAcknowledgedAtIsNullAndValidUntilAfter(
                        farmer.getId(), WeatherAlertType.HEATWAVE, now)) {
            createAlertAndNotification(
                    farmer,
                    WeatherAlertType.HEATWAVE,
                    AlertSeverity.WARNING,
                    "High Heat Forecast (" + hotDay.tempMaxC() + " °C on " + hotDay.forecastDate() + ")",
                    "Forecast max temperature reaches " + hotDay.tempMaxC() + " °C. Schedule irrigation during early morning or evening.",
                    "Threshold >= " + heatwaveTempCThreshold + " °C (decision support only)",
                    now,
                    validUntil,
                    "wx-heat-" + farmer.getId() + "-" + hotDay.forecastDate());
        }
    }

    private void createAlertAndNotification(
            FarmerProfileEntity farmer,
            WeatherAlertType type,
            AlertSeverity severity,
            String title,
            String description,
            String thresholdDetails,
            Instant validFrom,
            Instant validUntil,
            String dedupeKey) {
        WeatherAlertEntity alert = new WeatherAlertEntity();
        alert.setFarmer(farmer);
        alert.setAlertType(type);
        alert.setSeverity(severity);
        alert.setTitle(title);
        alert.setDescription(description);
        alert.setThresholdDetails(thresholdDetails);
        alert.setValidFrom(validFrom);
        alert.setValidUntil(validUntil);
        alert.setDemo(false);
        alertRepository.save(alert);

        if (!notificationRepository.existsByDedupeKey(dedupeKey)) {
            NotificationEntity notif = new NotificationEntity();
            notif.setUser(farmer.getUser());
            notif.setCategory(NotificationCategory.WEATHER_ALERT);
            notif.setTitle(title);
            notif.setMessage(description);
            notif.setDemo(false);
            notif.setDedupeKey(dedupeKey);
            notificationRepository.save(notif);
        }
    }

    private List<HistoricalSnapshotDto> loadHistory(Long farmerId) {
        return snapshotRepository
                .findTop10ByFarmerIdAndSnapshotTypeInOrderByFetchedAtDesc(
                        farmerId, List.of(SnapshotType.CURRENT, SnapshotType.HISTORICAL))
                .stream()
                .map(s -> new HistoricalSnapshotDto(
                        s.getId(),
                        s.getProviderName(),
                        s.getTempCurrentC(),
                        s.getHumidityPct(),
                        s.getRainfallMm(),
                        s.getConditionSummary(),
                        s.getFetchedAt()))
                .toList();
    }

    private List<String> buildClimateSuggestions(CurrentWeatherDto current, List<ForecastDayDto> forecast) {
        List<String> tips = new ArrayList<>();
        if (current.humidityPct() != null && current.humidityPct().compareTo(BigDecimal.valueOf(80)) >= 0) {
            tips.add("Relative humidity is high (" + current.humidityPct() + "%): inspect foliage for fungal diseases and avoid evening overhead irrigation.");
        }
        if (current.windSpeedKmh() != null && current.windSpeedKmh().compareTo(BigDecimal.valueOf(20)) >= 0) {
            tips.add("Elevated wind speed (" + current.windSpeedKmh() + " km/h): avoid foliar pesticide or fertilizer spraying to minimize drift.");
        }
        boolean heavyRainAhead = forecast.stream()
                .anyMatch(d -> d.rainfallMm() != null && d.rainfallMm().compareTo(heavyRainMmThreshold) >= 0);
        if (heavyRainAhead) {
            tips.add("Heavy rainfall expected in the 7-day forecast: delay scheduled irrigation, clear field drainage channels, and protect harvested produce.");
        }
        boolean dryAhead = forecast.size() >= drySpellDaysThreshold
                && forecast.stream().allMatch(d -> d.rainfallMm() == null || d.rainfallMm().compareTo(BigDecimal.ONE) < 0);
        if (dryAhead) {
            tips.add("Multi-day dry spell forecasted: conserve soil moisture with mulching and prefer targeted drip irrigation.");
        }
        if (tips.isEmpty()) {
            tips.add("Forecast conditions appear moderate; continue routine crop monitoring and moisture checks.");
        }
        return tips;
    }

    private CurrentWeatherDto toCurrentDto(WeatherSnapshotEntity s) {
        return new CurrentWeatherDto(
                s.getTempCurrentC(),
                s.getTempMinC(),
                s.getTempMaxC(),
                s.getHumidityPct(),
                s.getRainfallMm(),
                s.getWindSpeedKmh(),
                s.getConditionSummary(),
                s.getFetchedAt(),
                s.getExpiresAt(),
                "DEMO_SEED".equalsIgnoreCase(s.getProviderName()));
    }

    private ForecastDayDto toForecastDto(WeatherSnapshotEntity s) {
        return new ForecastDayDto(
                s.getForecastDate(),
                s.getTempMinC(),
                s.getTempMaxC(),
                s.getRainfallMm(),
                s.getConditionSummary());
    }

    private WeatherAlertResponse toAlertResponse(WeatherAlertEntity a) {
        return new WeatherAlertResponse(
                a.getId(),
                a.getAlertType(),
                a.getSeverity(),
                a.getTitle(),
                a.getDescription(),
                a.getThresholdDetails(),
                a.getValidFrom(),
                a.getValidUntil(),
                a.isDemo(),
                a.getAcknowledgedAt());
    }

    private record ResolvedLocation(String label, BigDecimal latitude, BigDecimal longitude) {}
}
