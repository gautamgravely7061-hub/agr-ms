package com.agrms.backend.service;

import com.agrms.backend.dto.common.PagedResponse;
import com.agrms.backend.dto.recommendation.*;
import com.agrms.backend.entity.*;
import com.agrms.backend.entity.enums.RecommendationType;
import com.agrms.backend.entity.enums.SnapshotType;
import com.agrms.backend.exception.FieldValidationException;
import com.agrms.backend.exception.MlServiceUnavailableException;
import com.agrms.backend.exception.ResourceNotFoundException;
import com.agrms.backend.ml.MlServiceClient;
import com.agrms.backend.ml.MlServiceClient.*;
import com.agrms.backend.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecommendationService {

    private static final String DEGRADED_MODEL_VERSION = "backend-degraded-fallback-v1";

    private final FarmerProfileRepository farmerProfileRepository;
    private final FarmPlotRepository farmPlotRepository;
    private final CropRepository cropRepository;
    private final SoilProfileRepository soilProfileRepository;
    private final SoilReadingRepository soilReadingRepository;
    private final WeatherSnapshotRepository weatherSnapshotRepository;
    private final RecommendationRepository recommendationRepository;
    private final MlServiceClient mlServiceClient;
    private final ObjectMapper objectMapper;

    public RecommendationService(
            FarmerProfileRepository farmerProfileRepository,
            FarmPlotRepository farmPlotRepository,
            CropRepository cropRepository,
            SoilProfileRepository soilProfileRepository,
            SoilReadingRepository soilReadingRepository,
            WeatherSnapshotRepository weatherSnapshotRepository,
            RecommendationRepository recommendationRepository,
            MlServiceClient mlServiceClient,
            ObjectMapper objectMapper) {
        this.farmerProfileRepository = farmerProfileRepository;
        this.farmPlotRepository = farmPlotRepository;
        this.cropRepository = cropRepository;
        this.soilProfileRepository = soilProfileRepository;
        this.soilReadingRepository = soilReadingRepository;
        this.weatherSnapshotRepository = weatherSnapshotRepository;
        this.recommendationRepository = recommendationRepository;
        this.mlServiceClient = mlServiceClient;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public RecommendationResponse recommendCrop(Long userId, CropRecommendationRequest req) {
        FarmerProfileEntity farmer = requireFarmer(userId);
        FarmPlotEntity plot = resolveOwnedPlot(req.plotId(), userId);
        SoilContext soil = loadSoilContext(plot, userId);
        WeatherContext weather = loadWeatherContext(farmer.getId());

        Double nitrogen = coalesce(req.nitrogen(), soil.nitrogen());
        Double phosphorus = coalesce(req.phosphorus(), soil.phosphorus());
        Double potassium = coalesce(req.potassium(), soil.potassium());
        Double ph = coalesce(req.ph(), soil.ph());
        Double moisture = coalesce(req.moisture(), soil.moisture());
        Double temperature = coalesce(req.temperature(), weather.temperature());
        Double humidity = coalesce(req.humidity(), weather.humidity());
        Double rainfall = coalesce(req.rainfall(), weather.rainfall());
        String soilType = firstNonBlank(req.soilType(), soil.soilType());

        Map<String, String> missingFields = new LinkedHashMap<>();
        if (nitrogen == null) {
            missingFields.put("nitrogen", "Nitrogen (N) is required.");
        }
        if (phosphorus == null) {
            missingFields.put("phosphorus", "Phosphorus (P) is required.");
        }
        if (potassium == null) {
            missingFields.put("potassium", "Potassium (K) is required.");
        }
        if (ph == null) {
            missingFields.put("ph", "Soil pH is required.");
        }
        if (temperature == null) {
            missingFields.put("temperature", "Temperature (°C) is required.");
        }
        if (humidity == null) {
            missingFields.put("humidity", "Humidity (%) is required.");
        }
        if (rainfall == null) {
            missingFields.put("rainfall", "Rainfall (mm) is required.");
        }
        if (!missingFields.isEmpty()) {
            throw new FieldValidationException(
                    "Missing required soil or weather inputs: "
                            + String.join(", ", missingFields.keySet())
                            + ". Please enter all required values (missing inputs are not replaced with dataset medians).",
                    missingFields);
        }

        String location = trimToNull(farmer.getDistrict());
        int topK = req.topK() != null ? req.topK() : 3;

        MlCropRequest mlReq = new MlCropRequest(
                nitrogen, phosphorus, potassium, ph, moisture, temperature, humidity, rainfall,
                soilType, trimToNull(req.season()), location, topK);

        try {
            MlCropResponse mlRes = mlServiceClient.predictCrop(mlReq);
            String topCrops = mlRes.recommendations() != null
                    ? mlRes.recommendations().stream().map(MlCropSuggestion::crop).collect(Collectors.joining(", "))
                    : "None";
            String summary = "Top suggested crops: " + topCrops;
            String warnings = mlRes.warnings() != null && !mlRes.warnings().isEmpty()
                    ? String.join(" | ", mlRes.warnings())
                    : null;

            return persistAndReturn(
                    farmer,
                    plot,
                    null,
                    RecommendationType.CROP,
                    mlReq,
                    mlRes,
                    summary,
                    mlRes.model_version(),
                    mlRes.is_fallback(),
                    false,
                    warnings);
        } catch (MlServiceUnavailableException ex) {
            Map<String, Object> fallbackOut = Map.of(
                    "status", "DEGRADED_FALLBACK",
                    "recommendations", List.of(),
                    "assumptions", List.of("Python ML microservice was unreachable; no statistical crop prediction generated."),
                    "warnings", List.of(ex.getMessage(), "Verify soil pH/NPK and local seasonal suitability manually."),
                    "disclaimer", "Degraded fallback notice because the ML microservice is temporarily offline.");

            return persistAndReturn(
                    farmer,
                    plot,
                    null,
                    RecommendationType.CROP,
                    mlReq,
                    fallbackOut,
                    "ML service temporarily unavailable — verify soil/weather manually or retry shortly.",
                    DEGRADED_MODEL_VERSION,
                    true,
                    true,
                    ex.getMessage());
        }
    }

    @Transactional
    public RecommendationResponse recommendFertilizer(Long userId, FertilizerRecommendationApiRequest req) {
        FarmerProfileEntity farmer = requireFarmer(userId);
        CropEntity crop = resolveOwnedCrop(req.cropId(), userId);
        FarmPlotEntity plot = req.plotId() != null
                ? resolveOwnedPlot(req.plotId(), userId)
                : (crop != null ? crop.getPlot() : null);

        String cropName = firstNonBlank(req.cropName(), crop != null ? crop.getCropName() : null);
        if (cropName == null) {
            throw new IllegalArgumentException("Provide either a cropName or select an existing crop.");
        }

        SoilContext soil = loadSoilContext(plot, userId);
        MlFertilizerRequest mlReq = new MlFertilizerRequest(
                cropName,
                firstNonBlank(req.growthStage(), crop != null ? crop.getGrowthStage() : null),
                firstNonBlank(req.soilType(), soil.soilType()),
                coalesce(req.nitrogen(), soil.nitrogen()),
                coalesce(req.phosphorus(), soil.phosphorus()),
                coalesce(req.potassium(), soil.potassium()),
                coalesce(req.ph(), soil.ph()),
                coalesce(req.soilMoisture(), soil.moisture()));

        try {
            MlFertilizerResponse mlRes = mlServiceClient.recommendFertilizer(mlReq);
            String warnings = mlRes.warnings() != null && !mlRes.warnings().isEmpty()
                    ? String.join(" | ", mlRes.warnings())
                    : null;

            return persistAndReturn(
                    farmer,
                    plot,
                    crop,
                    RecommendationType.FERTILIZER,
                    mlReq,
                    mlRes,
                    mlRes.explanation(),
                    mlRes.rule_version(),
                    mlRes.is_rules_based(),
                    false,
                    warnings);
        } catch (MlServiceUnavailableException ex) {
            Map<String, Object> fallbackOut = Map.of(
                    "status", "DEGRADED_FALLBACK",
                    "crop_name", cropName,
                    "assumptions", List.of("Python ML advisory service was unavailable."),
                    "warnings", List.of(ex.getMessage(), "Do not apply uncalibrated fertilizer doses; test soil NPK and consult extension guidance."),
                    "disclaimer", "Degraded fallback notice because the ML microservice is temporarily offline.");

            return persistAndReturn(
                    farmer,
                    plot,
                    crop,
                    RecommendationType.FERTILIZER,
                    mlReq,
                    fallbackOut,
                    "ML service unavailable — review soil test readings manually before applying fertilizer.",
                    DEGRADED_MODEL_VERSION,
                    true,
                    true,
                    ex.getMessage());
        }
    }

    @Transactional
    public RecommendationResponse recommendIrrigation(Long userId, IrrigationRecommendationApiRequest req) {
        FarmerProfileEntity farmer = requireFarmer(userId);
        CropEntity crop = resolveOwnedCrop(req.cropId(), userId);
        FarmPlotEntity plot = req.plotId() != null
                ? resolveOwnedPlot(req.plotId(), userId)
                : (crop != null ? crop.getPlot() : null);

        String cropName = firstNonBlank(req.cropName(), crop != null ? crop.getCropName() : null);
        if (cropName == null) {
            throw new IllegalArgumentException("Provide either a cropName or select an existing crop.");
        }

        SoilContext soil = loadSoilContext(plot, userId);
        WeatherContext weather = loadWeatherContext(farmer.getId());

        MlIrrigationRequest mlReq = new MlIrrigationRequest(
                cropName,
                firstNonBlank(req.growthStage(), crop != null ? crop.getGrowthStage() : null),
                firstNonBlank(req.soilType(), soil.soilType()),
                coalesce(req.soilMoisture(), soil.moisture()),
                coalesce(req.temperature(), weather.temperature()),
                coalesce(req.humidity(), weather.humidity()),
                coalesce(req.forecastRainMm(), weather.forecastRainNext24h()),
                coalesce(req.forecastMaxTempC(), weather.forecastMaxTemp()));

        try {
            MlIrrigationResponse mlRes = mlServiceClient.recommendIrrigation(mlReq);
            String warnings = mlRes.warnings() != null && !mlRes.warnings().isEmpty()
                    ? String.join(" | ", mlRes.warnings())
                    : null;

            return persistAndReturn(
                    farmer,
                    plot,
                    crop,
                    RecommendationType.IRRIGATION,
                    mlReq,
                    mlRes,
                    mlRes.explanation(),
                    mlRes.rule_version(),
                    mlRes.is_rules_based(),
                    false,
                    warnings);
        } catch (MlServiceUnavailableException ex) {
            Map<String, Object> fallbackOut = Map.of(
                    "status", "DEGRADED_FALLBACK",
                    "action", "MONITOR",
                    "crop_name", cropName,
                    "assumptions", List.of("Python ML advisory service was unavailable."),
                    "warnings", List.of(ex.getMessage(), "Check topsoil moisture and local rain forecast manually before irrigating."),
                    "disclaimer", "Degraded fallback notice because the ML microservice is temporarily offline.");

            return persistAndReturn(
                    farmer,
                    plot,
                    crop,
                    RecommendationType.IRRIGATION,
                    mlReq,
                    fallbackOut,
                    "ML service unavailable — inspect field moisture manually before watering.",
                    DEGRADED_MODEL_VERSION,
                    true,
                    true,
                    ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public PagedResponse<RecommendationResponse> listHistory(
            Long userId, RecommendationType recType, int page, int size) {
        FarmerProfileEntity farmer = requireFarmer(userId);
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        Page<RecommendationEntity> result = recType != null
                ? recommendationRepository.findByFarmerIdAndRecTypeOrderByCreatedAtDescIdDesc(
                        farmer.getId(), recType, pageable)
                : recommendationRepository.findByFarmerIdOrderByCreatedAtDescIdDesc(farmer.getId(), pageable);
        return PagedResponse.from(result.map(rec -> toResponse(rec, false)));
    }

    private RecommendationResponse persistAndReturn(
            FarmerProfileEntity farmer,
            FarmPlotEntity plot,
            CropEntity crop,
            RecommendationType recType,
            Object inputObj,
            Object outputObj,
            String summaryText,
            String modelVersion,
            boolean isFallback,
            boolean mlServiceUnavailable,
            String warningsText) {
        RecommendationEntity entity = new RecommendationEntity();
        entity.setFarmer(farmer);
        entity.setPlot(plot);
        entity.setCrop(crop);
        entity.setRecType(recType);
        entity.setInputSnapshotJson(toJson(inputObj));
        entity.setOutputJson(toJson(outputObj));
        entity.setSummaryText(summaryText);
        entity.setModelVersion(modelVersion);
        entity.setFallback(isFallback);
        entity.setWarningsText(warningsText);

        RecommendationEntity saved = recommendationRepository.save(entity);
        return toResponse(saved, mlServiceUnavailable);
    }

    private RecommendationResponse toResponse(RecommendationEntity rec, boolean mlServiceUnavailable) {
        return new RecommendationResponse(
                rec.getId(),
                rec.getRecType(),
                rec.getPlot() != null ? rec.getPlot().getId() : null,
                rec.getPlot() != null ? rec.getPlot().getPlotName() : null,
                rec.getCrop() != null ? rec.getCrop().getId() : null,
                rec.getCrop() != null ? rec.getCrop().getCropName() : null,
                rec.getSummaryText(),
                rec.getModelVersion(),
                rec.isFallback(),
                mlServiceUnavailable || DEGRADED_MODEL_VERSION.equals(rec.getModelVersion()),
                rec.getInputSnapshotJson(),
                rec.getOutputJson(),
                rec.getWarningsText(),
                rec.getCreatedAt());
    }

    private FarmerProfileEntity requireFarmer(Long userId) {
        return farmerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer profile not found."));
    }

    private FarmPlotEntity resolveOwnedPlot(Long plotId, Long userId) {
        if (plotId == null) return null;
        return farmPlotRepository.findByIdAndFarmerUserId(plotId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farm plot not found."));
    }

    private CropEntity resolveOwnedCrop(Long cropId, Long userId) {
        if (cropId == null) return null;
        return cropRepository.findByIdAndFarmerUserId(cropId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop record not found."));
    }

    private SoilContext loadSoilContext(FarmPlotEntity plot, Long userId) {
        if (plot == null) {
            return new SoilContext(null, null, null, null, null, null);
        }
        SoilProfileEntity profile = soilProfileRepository
                .findByPlotIdAndPlotFarmerUserId(plot.getId(), userId)
                .orElse(null);
        if (profile == null) {
            return new SoilContext(null, null, null, null, null, null);
        }
        List<SoilReadingEntity> readings =
                soilReadingRepository.findBySoilProfileIdOrderByMeasuredAtDescIdDesc(profile.getId());
        if (readings.isEmpty()) {
            return new SoilContext(
                    profile.getSoilType(),
                    null,
                    null,
                    null,
                    null,
                    toDouble(profile.getBaselineMoisturePct()));
        }
        SoilReadingEntity latest = readings.get(0);
        return new SoilContext(
                profile.getSoilType(),
                toDouble(latest.getNitrogenKgHa()),
                toDouble(latest.getPhosphorusKgHa()),
                toDouble(latest.getPotassiumKgHa()),
                toDouble(latest.getPh()),
                coalesce(toDouble(latest.getMoisturePct()), toDouble(profile.getBaselineMoisturePct())));
    }

    private WeatherContext loadWeatherContext(Long farmerId) {
        WeatherSnapshotEntity current = weatherSnapshotRepository
                .findTopByFarmerIdAndSnapshotTypeOrderByFetchedAtDesc(farmerId, SnapshotType.CURRENT)
                .orElse(null);
        List<WeatherSnapshotEntity> forecasts = weatherSnapshotRepository
                .findTop7ByFarmerIdAndSnapshotTypeOrderByForecastDateAsc(farmerId, SnapshotType.DAILY_FORECAST);

        Double temp = current != null ? toDouble(current.getTempCurrentC()) : null;
        Double humidity = current != null ? toDouble(current.getHumidityPct()) : null;
        Double rainfall = current != null ? toDouble(current.getRainfallMm()) : null;
        Double nextRain = forecasts.isEmpty() ? null : toDouble(forecasts.get(0).getRainfallMm());
        Double nextMaxTemp = forecasts.isEmpty() ? null : toDouble(forecasts.get(0).getTempMaxC());
        return new WeatherContext(temp, humidity, rainfall, nextRain, nextMaxTemp);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to serialize recommendation snapshot.", ex);
        }
    }

    private Double toDouble(BigDecimal val) {
        return val != null ? val.doubleValue() : null;
    }

    private Double coalesce(Double primary, Double fallback) {
        return primary != null ? primary : fallback;
    }

    private String firstNonBlank(String a, String b) {
        String trimmedA = trimToNull(a);
        return trimmedA != null ? trimmedA : trimToNull(b);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record SoilContext(
            String soilType, Double nitrogen, Double phosphorus, Double potassium, Double ph, Double moisture) {}

    private record WeatherContext(
            Double temperature, Double humidity, Double rainfall, Double forecastRainNext24h, Double forecastMaxTemp) {}
}
