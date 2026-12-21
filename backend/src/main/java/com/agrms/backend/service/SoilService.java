package com.agrms.backend.service;

import com.agrms.backend.dto.soil.*;
import com.agrms.backend.dto.soil.PlotSoilOverviewResponse.SoilTrendSummary;
import com.agrms.backend.entity.*;
import com.agrms.backend.exception.DuplicateResourceException;
import com.agrms.backend.exception.ResourceNotFoundException;
import com.agrms.backend.repository.*;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SoilService {

    private final FarmPlotRepository farmPlotRepository;
    private final SoilProfileRepository soilProfileRepository;
    private final SoilReadingRepository soilReadingRepository;
    private final SoilReferenceBenchmarkRepository benchmarkRepository;
    private final UserRepository userRepository;

    public SoilService(
            FarmPlotRepository farmPlotRepository,
            SoilProfileRepository soilProfileRepository,
            SoilReadingRepository soilReadingRepository,
            SoilReferenceBenchmarkRepository benchmarkRepository,
            UserRepository userRepository) {
        this.farmPlotRepository = farmPlotRepository;
        this.soilProfileRepository = soilProfileRepository;
        this.soilReadingRepository = soilReadingRepository;
        this.benchmarkRepository = benchmarkRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PlotSoilOverviewResponse getPlotSoilOverview(Long userId, Long plotId) {
        FarmPlotEntity plot = farmPlotRepository.findByIdAndFarmerUserId(plotId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farm plot not found."));

        SoilProfileEntity profile = soilProfileRepository
                .findByPlotIdAndPlotFarmerUserId(plot.getId(), userId)
                .orElse(null);

        if (profile == null) {
            return new PlotSoilOverviewResponse(
                    plot.getId(), plot.getPlotName(), null, null, null, List.of());
        }

        List<SoilReadingResponse> readings = soilReadingRepository
                .findBySoilProfileIdOrderByMeasuredAtDescIdDesc(profile.getId())
                .stream()
                .map(this::toReadingResponse)
                .toList();

        SoilReadingResponse latest = readings.isEmpty() ? null : readings.get(0);
        SoilTrendSummary trend = readings.size() >= 2
                ? computeTrend(readings.get(0), readings.get(1))
                : null;

        return new PlotSoilOverviewResponse(
                plot.getId(),
                plot.getPlotName(),
                toProfileResponse(profile),
                latest,
                trend,
                readings);
    }

    @Transactional
    public SoilProfileResponse upsertSoilProfile(Long userId, Long plotId, SoilProfileRequest request) {
        FarmPlotEntity plot = farmPlotRepository.findByIdAndFarmerUserId(plotId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farm plot not found."));

        SoilProfileEntity profile = soilProfileRepository
                .findByPlotIdAndPlotFarmerUserId(plotId, userId)
                .orElseGet(() -> {
                    SoilProfileEntity created = new SoilProfileEntity();
                    created.setPlot(plot);
                    return created;
                });

        String normalizedType = request.soilType().trim().toUpperCase();
        SoilReferenceBenchmarkEntity ref = resolveBenchmark(request.soilReferenceId(), normalizedType);

        profile.setSoilType(normalizedType);
        profile.setSoilReference(ref);
        profile.setBaselineMoisturePct(request.baselineMoisturePct());
        profile.setNotes(trimToNull(request.notes()));

        return toProfileResponse(soilProfileRepository.save(profile));
    }

    @Transactional
    public SoilReadingResponse addSoilReading(Long userId, Long plotId, SoilReadingRequest request) {
        if (request.ph() == null
                && request.nitrogenKgHa() == null
                && request.phosphorusKgHa() == null
                && request.potassiumKgHa() == null
                && request.moisturePct() == null) {
            throw new IllegalArgumentException(
                    "Provide at least one soil measurement (pH, N, P, K, or moisture).");
        }

        SoilProfileEntity profile = soilProfileRepository
                .findByPlotIdAndPlotFarmerUserId(plotId, userId)
                .orElseThrow(() -> new IllegalStateException(
                        "Create a soil profile for this plot before adding soil readings."));

        SoilReadingEntity reading = new SoilReadingEntity();
        reading.setSoilProfile(profile);
        reading.setPh(request.ph());
        reading.setNitrogenKgHa(request.nitrogenKgHa());
        reading.setPhosphorusKgHa(request.phosphorusKgHa());
        reading.setPotassiumKgHa(request.potassiumKgHa());
        reading.setMoisturePct(request.moisturePct());
        reading.setSource(request.source());
        reading.setLabReference(trimToNull(request.labReference()));
        reading.setMeasuredAt(request.measuredAt());
        reading.setNotes(trimToNull(request.notes()));

        return toReadingResponse(soilReadingRepository.save(reading));
    }

    @Transactional
    public void deleteSoilReading(Long userId, Long plotId, Long readingId) {
        SoilReadingEntity reading = soilReadingRepository
                .findByIdAndSoilProfilePlotIdAndSoilProfilePlotFarmerUserId(readingId, plotId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Soil reading not found."));
        soilReadingRepository.delete(reading);
    }

    @Transactional(readOnly = true)
    public List<SoilBenchmarkResponse> listBenchmarks(boolean includeInactive) {
        List<SoilReferenceBenchmarkEntity> list = includeInactive
                ? benchmarkRepository.findAllByOrderBySoilTypeAsc()
                : benchmarkRepository.findByActiveTrueOrderBySoilTypeAsc();
        return list.stream().map(this::toBenchmarkResponse).toList();
    }

    @Transactional
    public SoilBenchmarkResponse createBenchmark(Long adminUserId, SoilBenchmarkRequest request) {
        validateBenchmarkRanges(request);
        String normalizedType = request.soilType().trim().toUpperCase();
        if (benchmarkRepository.existsBySoilTypeIgnoreCase(normalizedType)) {
            throw new DuplicateResourceException("Soil benchmark for '" + normalizedType + "' already exists.");
        }

        SoilReferenceBenchmarkEntity entity = new SoilReferenceBenchmarkEntity();
        entity.setSoilType(normalizedType);
        entity.setCreatedBy(userRepository.getReferenceById(adminUserId));
        applyBenchmarkFields(entity, request);
        return toBenchmarkResponse(benchmarkRepository.save(entity));
    }

    @Transactional
    public SoilBenchmarkResponse updateBenchmark(Long benchmarkId, SoilBenchmarkRequest request) {
        validateBenchmarkRanges(request);
        SoilReferenceBenchmarkEntity entity = benchmarkRepository.findById(benchmarkId)
                .orElseThrow(() -> new ResourceNotFoundException("Soil reference benchmark not found."));

        String normalizedType = request.soilType().trim().toUpperCase();
        benchmarkRepository.findBySoilTypeIgnoreCase(normalizedType).ifPresent(existing -> {
            if (!existing.getId().equals(benchmarkId)) {
                throw new DuplicateResourceException("Soil benchmark for '" + normalizedType + "' already exists.");
            }
        });

        entity.setSoilType(normalizedType);
        applyBenchmarkFields(entity, request);
        return toBenchmarkResponse(benchmarkRepository.save(entity));
    }

    private SoilReferenceBenchmarkEntity resolveBenchmark(Long refId, String soilType) {
        if (refId != null) {
            return benchmarkRepository.findById(refId)
                    .orElseThrow(() -> new ResourceNotFoundException("Soil reference benchmark not found."));
        }
        return benchmarkRepository.findBySoilTypeIgnoreCase(soilType).orElse(null);
    }

    private void applyBenchmarkFields(SoilReferenceBenchmarkEntity entity, SoilBenchmarkRequest request) {
        entity.setDescription(trimToNull(request.description()));
        entity.setWaterRetentionClass(trimToNull(request.waterRetentionClass()));
        entity.setIdealPhMin(request.idealPhMin());
        entity.setIdealPhMax(request.idealPhMax());
        entity.setIdealNMin(request.idealNMin());
        entity.setIdealNMax(request.idealNMax());
        entity.setIdealPMin(request.idealPMin());
        entity.setIdealPMax(request.idealPMax());
        entity.setIdealKMin(request.idealKMin());
        entity.setIdealKMax(request.idealKMax());
        if (request.active() != null) {
            entity.setActive(request.active());
        }
    }

    private void validateBenchmarkRanges(SoilBenchmarkRequest r) {
        checkMinMax("pH", r.idealPhMin(), r.idealPhMax());
        checkMinMax("Nitrogen", r.idealNMin(), r.idealNMax());
        checkMinMax("Phosphorus", r.idealPMin(), r.idealPMax());
        checkMinMax("Potassium", r.idealKMin(), r.idealKMax());
    }

    private void checkMinMax(String label, BigDecimal min, BigDecimal max) {
        if (min != null && max != null && min.compareTo(max) > 0) {
            throw new IllegalArgumentException(label + " minimum cannot exceed maximum.");
        }
    }

    private SoilTrendSummary computeTrend(SoilReadingResponse latest, SoilReadingResponse previous) {
        return new SoilTrendSummary(
                diff(latest.ph(), previous.ph()),
                diff(latest.nitrogenKgHa(), previous.nitrogenKgHa()),
                diff(latest.phosphorusKgHa(), previous.phosphorusKgHa()),
                diff(latest.potassiumKgHa(), previous.potassiumKgHa()),
                diff(latest.moisturePct(), previous.moisturePct()),
                previous.measuredAt().toString());
    }

    private BigDecimal diff(BigDecimal current, BigDecimal previous) {
        if (current == null || previous == null) {
            return null;
        }
        return current.subtract(previous);
    }

    private SoilProfileResponse toProfileResponse(SoilProfileEntity profile) {
        return new SoilProfileResponse(
                profile.getId(),
                profile.getPlot().getId(),
                profile.getSoilType(),
                profile.getSoilReference() != null ? profile.getSoilReference().getId() : null,
                profile.getBaselineMoisturePct(),
                profile.getNotes(),
                profile.getSoilReference() != null ? toBenchmarkResponse(profile.getSoilReference()) : null,
                profile.getUpdatedAt());
    }

    private SoilReadingResponse toReadingResponse(SoilReadingEntity reading) {
        return new SoilReadingResponse(
                reading.getId(),
                reading.getSoilProfile().getId(),
                reading.getPh(),
                reading.getNitrogenKgHa(),
                reading.getPhosphorusKgHa(),
                reading.getPotassiumKgHa(),
                reading.getMoisturePct(),
                reading.getSource(),
                reading.getLabReference(),
                reading.getMeasuredAt(),
                reading.getNotes());
    }

    private SoilBenchmarkResponse toBenchmarkResponse(SoilReferenceBenchmarkEntity b) {
        return new SoilBenchmarkResponse(
                b.getId(),
                b.getSoilType(),
                b.getDescription(),
                b.getWaterRetentionClass(),
                b.getIdealPhMin(),
                b.getIdealPhMax(),
                b.getIdealNMin(),
                b.getIdealNMax(),
                b.getIdealPMin(),
                b.getIdealPMax(),
                b.getIdealKMin(),
                b.getIdealKMax(),
                b.isActive());
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
