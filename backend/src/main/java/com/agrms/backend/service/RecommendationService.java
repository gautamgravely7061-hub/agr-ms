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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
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
            List<Map<String, Object>> fallbackRecs = buildDegradedCropRules(
                    nitrogen, phosphorus, potassium, ph, temperature, rainfall, soilType, req.season(), topK);
            String topFallbackNames = fallbackRecs.stream()
                    .map(m -> String.valueOf(m.get("crop")))
                    .collect(Collectors.joining(", "));
            Map<String, Object> fallbackOut = new LinkedHashMap<>();
            fallbackOut.put("status", "DEGRADED_FALLBACK");
            fallbackOut.put("model_version", DEGRADED_MODEL_VERSION);
            fallbackOut.put("is_fallback", true);
            fallbackOut.put("recommendations", fallbackRecs);
            fallbackOut.put("assumptions", List.of(
                    "Python ML microservice was unreachable; no statistical ML probability scores were generated.",
                    "Showing clearly labeled deterministic agronomic rules-based crop rankings instead."));
            fallbackOut.put("warnings", List.of(
                    ex.getMessage(),
                    "Ensure Python FastAPI ML service is running and reachable from Spring Boot for Random Forest predictions."));
            fallbackOut.put("disclaimer", "Rules-based degraded fallback output only (score omitted); not a trained ML prediction.");

            return persistAndReturn(
                    farmer,
                    plot,
                    null,
                    RecommendationType.CROP,
                    mlReq,
                    fallbackOut,
                    "ML service unavailable — rules-based fallback suggestions: " + topFallbackNames,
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
            List<String> actions = new ArrayList<>();
            if (mlReq.nitrogen() != null && mlReq.nitrogen() < 80) {
                actions.add("Measured Nitrogen (" + mlReq.nitrogen() + " kg/ha) is relatively low; plan split nitrogen support during active growth.");
            }
            if (mlReq.phosphorus() != null && mlReq.phosphorus() < 30) {
                actions.add("Measured Phosphorus (" + mlReq.phosphorus() + " kg/ha) is modest; check basal P sufficiency.");
            }
            if (mlReq.potassium() != null && mlReq.potassium() < 120) {
                actions.add("Measured Potassium (" + mlReq.potassium() + " kg/ha) is below high-demand cereal/fruit bands.");
            }
            if (mlReq.ph() != null && (mlReq.ph() < 5.5 || mlReq.ph() > 8.0)) {
                actions.add("Soil pH (" + mlReq.ph() + ") is outside 5.5–8.0; prioritize soil amendment before heavy synthetic dosing.");
            }
            if (actions.isEmpty()) {
                actions.add("Verify soil test N, P, K and pH against local extension targets before applying synthetic fertilizers.");
            }

            Map<String, Object> fallbackOut = new LinkedHashMap<>();
            fallbackOut.put("status", "DEGRADED_FALLBACK");
            fallbackOut.put("crop_name", cropName);
            fallbackOut.put("is_rules_based", true);
            fallbackOut.put("suggested_actions", actions);
            fallbackOut.put("assumptions", List.of("Python ML advisory service was unavailable; basic local soil thresholds applied."));
            fallbackOut.put("warnings", List.of(ex.getMessage(), "Restart ML service on configured port for full crop-specific nutrient band evaluation."));
            fallbackOut.put("disclaimer", "Degraded fallback notice because the ML microservice is temporarily offline.");

            return persistAndReturn(
                    farmer,
                    plot,
                    crop,
                    RecommendationType.FERTILIZER,
                    mlReq,
                    fallbackOut,
                    "ML service unavailable — basic soil pH/NPK check provided for " + cropName + ".",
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
            String action = "MONITOR";
            String note = "Inspect root-zone moisture manually before watering.";
            List<String> rationale = new ArrayList<>();
            if (mlReq.forecast_rain_mm() != null && mlReq.forecast_rain_mm() >= 15.0) {
                action = "HOLD";
                note = "Hold irrigation ahead of expected rainfall (" + mlReq.forecast_rain_mm() + " mm).";
                rationale.add(note);
            } else if (mlReq.soil_moisture() != null && mlReq.soil_moisture() < 30.0) {
                action = "IRRIGATE";
                note = "Soil moisture (" + mlReq.soil_moisture() + "%) is below 30%; irrigate during cool hours.";
                rationale.add(note);
            } else {
                rationale.add("Python ML service was offline; manual field moisture check advised.");
            }

            Map<String, Object> fallbackOut = new LinkedHashMap<>();
            fallbackOut.put("status", "DEGRADED_FALLBACK");
            fallbackOut.put("action", action);
            fallbackOut.put("crop_name", cropName);
            fallbackOut.put("schedule_note", note);
            fallbackOut.put("rationale", rationale);
            fallbackOut.put("assumptions", List.of("Python ML advisory service was unavailable; basic moisture/rain rule applied."));
            fallbackOut.put("warnings", List.of(ex.getMessage(), "Restart ML service on configured port for growth-stage and soil-type irrigation advisory."));
            fallbackOut.put("disclaimer", "Degraded fallback notice because the ML microservice is temporarily offline.");

            return persistAndReturn(
                    farmer,
                    plot,
                    crop,
                    RecommendationType.IRRIGATION,
                    mlReq,
                    fallbackOut,
                    "ML service unavailable — fallback irrigation check: " + action + " (" + note + ")",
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

    private List<Map<String, Object>> buildDegradedCropRules(
            double nitrogen,
            double phosphorus,
            double potassium,
            double ph,
            double temperature,
            double rainfall,
            String soilType,
            String season,
            int topK) {
        record RuleCrop(
                String crop,
                double phMin,
                double phMax,
                double tempMin,
                double tempMax,
                double rainMin,
                double rainMax,
                double minN,
                List<String> soils,
                List<String> seasons,
                String note) {}

        List<RuleCrop> catalog = List.of(
                new RuleCrop("rice", 5.5, 7.0, 20, 35, 150, 300, 80, List.of("ALLUVIAL", "LOAMY", "CLAYEY"), List.of("KHARIF"), "Prefers warm temperature and high water/rainfall availability."),
                new RuleCrop("wheat", 6.0, 7.5, 12, 25, 40, 120, 60, List.of("ALLUVIAL", "LOAMY", "BLACK"), List.of("RABI"), "Best suited for cool winter conditions and loamy/alluvial soils."),
                new RuleCrop("maize", 5.8, 7.2, 18, 32, 60, 150, 70, List.of("LOAMY", "ALLUVIAL", "RED"), List.of("KHARIF", "RABI"), "Versatile cereal thriving in well-drained loam with adequate nitrogen."),
                new RuleCrop("cotton", 6.0, 8.2, 21, 35, 50, 130, 50, List.of("BLACK", "ALLUVIAL", "LOAMY"), List.of("KHARIF"), "Matches deep moisture-retentive black/regur and neutral-alkaline soils."),
                new RuleCrop("chickpea", 6.0, 7.8, 15, 28, 20, 80, 15, List.of("LOAMY", "BLACK", "SANDY", "RED"), List.of("RABI"), "Low nitrogen demand pulse well suited to dryland rabi plots."),
                new RuleCrop("watermelon", 6.0, 7.0, 22, 36, 30, 90, 60, List.of("SANDY", "LOAMY"), List.of("ZAID"), "Warm-season crop suited to friable sandy/loamy soils."));

        String soilNorm = soilType != null ? soilType.trim().toUpperCase(Locale.ROOT) : "";
        String seasonNorm = season != null ? season.trim().toUpperCase(Locale.ROOT) : "";

        record ScoredRule(int pts, RuleCrop spec, List<String> reasons) {}
        List<ScoredRule> scored = new ArrayList<>();
        for (RuleCrop spec : catalog) {
            int pts = 0;
            List<String> reasons = new ArrayList<>();
            if (ph >= spec.phMin && ph <= spec.phMax) {
                pts += 2;
                reasons.add("pH " + ph + " fits range (" + spec.phMin + "–" + spec.phMax + ").");
            }
            if (temperature >= spec.tempMin && temperature <= spec.tempMax) {
                pts += 2;
                reasons.add("Temperature " + temperature + "°C fits band (" + spec.tempMin + "–" + spec.tempMax + "°C).");
            }
            if (rainfall >= spec.rainMin && rainfall <= spec.rainMax) {
                pts += 2;
                reasons.add("Rainfall " + rainfall + " mm matches water profile.");
            }
            if (nitrogen >= spec.minN) {
                pts += 1;
                reasons.add("Nitrogen (" + nitrogen + " kg/ha) meets minimum guideline (>= " + spec.minN + ").");
            }
            if (!soilNorm.isEmpty() && spec.soils.contains(soilNorm)) {
                pts += 2;
                reasons.add("Compatible with " + soilNorm + " soil.");
            }
            if (!seasonNorm.isEmpty() && spec.seasons.contains(seasonNorm)) {
                pts += 2;
                reasons.add("Suitable for " + seasonNorm + " season.");
            }
            reasons.add(spec.note);
            scored.add(new ScoredRule(pts, spec, reasons));
        }

        scored.sort(Comparator.comparingInt(ScoredRule::pts).reversed());
        int limit = Math.min(Math.max(1, topK), scored.size());
        List<Map<String, Object>> output = new ArrayList<>();
        for (int i = 0; i < limit; i++) {
            ScoredRule entry = scored.get(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("crop", entry.spec.crop);
            item.put("rank", i + 1);
            item.put("score", null);
            item.put("score_type", "rules_rank_only");
            item.put("reasons", entry.reasons);
            output.add(item);
        }
        return output;
    }
}
