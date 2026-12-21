package com.agrms.backend.service;

import com.agrms.backend.dto.common.PagedResponse;
import com.agrms.backend.dto.crop.*;
import com.agrms.backend.dto.crop.CropDetailResponse.TimelineEvent;
import com.agrms.backend.entity.*;
import com.agrms.backend.entity.enums.CropStatus;
import com.agrms.backend.entity.enums.IrrigationStatus;
import com.agrms.backend.exception.ResourceNotFoundException;
import com.agrms.backend.repository.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CropService {

    private final CropRepository cropRepository;
    private final FarmPlotRepository farmPlotRepository;
    private final MasterCropRepository masterCropRepository;
    private final FertilizerLogRepository fertilizerLogRepository;
    private final IrrigationScheduleRepository irrigationScheduleRepository;

    public CropService(
            CropRepository cropRepository,
            FarmPlotRepository farmPlotRepository,
            MasterCropRepository masterCropRepository,
            FertilizerLogRepository fertilizerLogRepository,
            IrrigationScheduleRepository irrigationScheduleRepository) {
        this.cropRepository = cropRepository;
        this.farmPlotRepository = farmPlotRepository;
        this.masterCropRepository = masterCropRepository;
        this.fertilizerLogRepository = fertilizerLogRepository;
        this.irrigationScheduleRepository = irrigationScheduleRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<CropSummaryResponse> listCrops(
            Long userId, String search, CropStatus status, Long plotId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        String normalizedSearch = trimToNull(search);

        PageRequest pageable = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Order.desc("plantingDate"), Sort.Order.desc("id")));

        Page<CropSummaryResponse> mapped = cropRepository
                .searchFarmerCrops(userId, status, plotId, normalizedSearch, pageable)
                .map(this::toSummary);

        return PagedResponse.from(mapped);
    }

    @Transactional(readOnly = true)
    public CropDetailResponse getCropDetail(Long userId, Long cropId) {
        CropEntity crop = requireOwnedCrop(cropId, userId);
        List<FertilizerLogResponse> fertilizers = fertilizerLogRepository
                .findByCropIdOrderByAppliedAtDescCreatedAtDesc(crop.getId())
                .stream()
                .map(this::toFertilizerResponse)
                .toList();
        List<IrrigationScheduleResponse> irrigations = irrigationScheduleRepository
                .findByCropIdOrderByScheduledDateAscIdAsc(crop.getId())
                .stream()
                .map(this::toIrrigationResponse)
                .toList();
        List<TimelineEvent> timeline = buildTimeline(crop, fertilizers, irrigations);

        return new CropDetailResponse(
                crop.getId(),
                crop.getPlot().getId(),
                crop.getPlot().getPlotName(),
                crop.getMasterCrop() != null ? crop.getMasterCrop().getId() : null,
                crop.getCropName(),
                crop.getVariety(),
                crop.getPlantedAreaValue(),
                crop.getPlantedAreaUnit(),
                crop.getPlantingDate(),
                crop.getExpectedHarvestDate(),
                crop.getActualHarvestDate(),
                crop.getStatus(),
                crop.getGrowthStage(),
                crop.getNotes(),
                crop.getCreatedAt(),
                crop.getUpdatedAt(),
                fertilizers,
                irrigations,
                timeline);
    }

    @Transactional
    public CropSummaryResponse createCrop(Long userId, CropRequest request) {
        validateCropDates(request.plantingDate(), request.expectedHarvestDate(), request.actualHarvestDate());
        FarmPlotEntity plot = farmPlotRepository.findByIdAndFarmerUserId(request.plotId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected farm plot was not found."));

        CropEntity crop = new CropEntity();
        crop.setFarmer(plot.getFarmer());
        applyCropFields(crop, plot, request);
        return toSummary(cropRepository.save(crop));
    }

    @Transactional
    public CropSummaryResponse updateCrop(Long userId, Long cropId, CropRequest request) {
        validateCropDates(request.plantingDate(), request.expectedHarvestDate(), request.actualHarvestDate());
        CropEntity crop = requireOwnedCrop(cropId, userId);
        FarmPlotEntity plot = farmPlotRepository.findByIdAndFarmerUserId(request.plotId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected farm plot was not found."));

        applyCropFields(crop, plot, request);
        return toSummary(cropRepository.save(crop));
    }

    @Transactional
    public void deleteCrop(Long userId, Long cropId) {
        CropEntity crop = requireOwnedCrop(cropId, userId);
        cropRepository.delete(crop);
    }

    @Transactional
    public FertilizerLogResponse addFertilizerLog(Long userId, Long cropId, FertilizerLogRequest request) {
        CropEntity crop = requireOwnedCrop(cropId, userId);
        if (request.appliedAt().isBefore(crop.getPlantingDate())) {
            throw new IllegalArgumentException("Fertilizer application date cannot be before planting date.");
        }

        FertilizerLogEntity log = new FertilizerLogEntity();
        log.setCrop(crop);
        log.setFertilizerName(request.fertilizerName().trim());
        log.setNpkRatio(trimToNull(request.npkRatio()));
        log.setQuantityValue(request.quantityValue());
        log.setQuantityUnit(request.quantityUnit().trim().toUpperCase());
        log.setApplicationMethod(trimToNull(request.applicationMethod()));
        log.setAppliedAt(request.appliedAt());
        log.setNotes(trimToNull(request.notes()));
        return toFertilizerResponse(fertilizerLogRepository.save(log));
    }

    @Transactional
    public void deleteFertilizerLog(Long userId, Long cropId, Long logId) {
        CropEntity crop = requireOwnedCrop(cropId, userId);
        FertilizerLogEntity log = fertilizerLogRepository.findByIdAndCropId(logId, crop.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Fertilizer log not found."));
        fertilizerLogRepository.delete(log);
    }

    @Transactional
    public IrrigationScheduleResponse addIrrigationSchedule(
            Long userId, Long cropId, IrrigationScheduleRequest request) {
        CropEntity crop = requireOwnedCrop(cropId, userId);
        if (request.scheduledDate().isBefore(crop.getPlantingDate())) {
            throw new IllegalArgumentException("Irrigation scheduled date cannot be before planting date.");
        }

        IrrigationScheduleEntity schedule = new IrrigationScheduleEntity();
        schedule.setCrop(crop);
        schedule.setScheduledDate(request.scheduledDate());
        schedule.setScheduledTime(request.scheduledTime());
        schedule.setWaterAmountLiters(request.waterAmountLiters());
        schedule.setIrrigationMethod(trimToNull(request.irrigationMethod()));
        IrrigationStatus initialStatus = request.status() != null ? request.status() : IrrigationStatus.SCHEDULED;
        schedule.setStatus(initialStatus);
        if (initialStatus == IrrigationStatus.COMPLETED) {
            schedule.setCompletedAt(Instant.now());
        }
        schedule.setNotes(trimToNull(request.notes()));
        return toIrrigationResponse(irrigationScheduleRepository.save(schedule));
    }

    @Transactional
    public IrrigationScheduleResponse updateIrrigationStatus(
            Long userId, Long cropId, Long scheduleId, IrrigationStatusUpdateRequest request) {
        CropEntity crop = requireOwnedCrop(cropId, userId);
        IrrigationScheduleEntity schedule = irrigationScheduleRepository
                .findByIdAndCropId(scheduleId, crop.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Irrigation schedule not found."));

        schedule.setStatus(request.status());
        schedule.setCompletedAt(request.status() == IrrigationStatus.COMPLETED ? Instant.now() : null);
        return toIrrigationResponse(irrigationScheduleRepository.save(schedule));
    }

    @Transactional
    public void deleteIrrigationSchedule(Long userId, Long cropId, Long scheduleId) {
        CropEntity crop = requireOwnedCrop(cropId, userId);
        IrrigationScheduleEntity schedule = irrigationScheduleRepository
                .findByIdAndCropId(scheduleId, crop.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Irrigation schedule not found."));
        irrigationScheduleRepository.delete(schedule);
    }

    @Transactional(readOnly = true)
    public List<FarmerIrrigationScheduleResponse> listAllMyIrrigationSchedules(Long userId) {
        return irrigationScheduleRepository.findAllByFarmerUserId(userId).stream()
                .map(ir -> new FarmerIrrigationScheduleResponse(
                        ir.getId(),
                        ir.getCrop().getId(),
                        ir.getCrop().getCropName(),
                        ir.getCrop().getPlot().getId(),
                        ir.getCrop().getPlot().getPlotName(),
                        ir.getScheduledDate(),
                        ir.getScheduledTime(),
                        ir.getWaterAmountLiters(),
                        ir.getIrrigationMethod(),
                        ir.getStatus(),
                        ir.getCompletedAt(),
                        ir.getNotes(),
                        ir.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MasterCropOptionResponse> listMasterCropOptions() {
        return masterCropRepository.findByActiveTrueOrderByCropNameAsc().stream()
                .map(m -> new MasterCropOptionResponse(
                        m.getId(),
                        m.getCropName(),
                        m.getCategory(),
                        m.getTypicalSeason(),
                        m.getTypicalDurationDays()))
                .toList();
    }

    private CropEntity requireOwnedCrop(Long cropId, Long userId) {
        return cropRepository.findByIdAndFarmerUserId(cropId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop record not found."));
    }

    private void applyCropFields(CropEntity crop, FarmPlotEntity plot, CropRequest request) {
        crop.setPlot(plot);
        if (request.masterCropId() != null) {
            MasterCropEntity master = masterCropRepository.findById(request.masterCropId())
                    .orElseThrow(() -> new ResourceNotFoundException("Master crop reference not found."));
            crop.setMasterCrop(master);
        } else {
            crop.setMasterCrop(null);
        }
        crop.setCropName(request.cropName().trim());
        crop.setVariety(trimToNull(request.variety()));
        crop.setPlantedAreaValue(request.plantedAreaValue());
        crop.setPlantedAreaUnit(request.plantedAreaUnit());
        crop.setPlantingDate(request.plantingDate());
        crop.setExpectedHarvestDate(request.expectedHarvestDate());
        crop.setActualHarvestDate(request.actualHarvestDate());
        crop.setStatus(request.status());
        crop.setGrowthStage(trimToNull(request.growthStage()));
        crop.setNotes(trimToNull(request.notes()));
    }

    private void validateCropDates(LocalDate plantingDate, LocalDate expectedHarvestDate, LocalDate actualHarvestDate) {
        if (expectedHarvestDate != null && expectedHarvestDate.isBefore(plantingDate)) {
            throw new IllegalArgumentException("Expected harvest date cannot be before planting date.");
        }
        if (actualHarvestDate != null && actualHarvestDate.isBefore(plantingDate)) {
            throw new IllegalArgumentException("Actual harvest date cannot be before planting date.");
        }
    }

    private List<TimelineEvent> buildTimeline(
            CropEntity crop,
            List<FertilizerLogResponse> fertilizers,
            List<IrrigationScheduleResponse> irrigations) {
        List<TimelineEvent> events = new ArrayList<>();
        events.add(new TimelineEvent(
                crop.getPlantingDate(),
                "PLANTING",
                "Crop Sown: " + crop.getCropName(),
                crop.getPlantedAreaValue() + " " + crop.getPlantedAreaUnit() + " on " + crop.getPlot().getPlotName()));

        for (FertilizerLogResponse f : fertilizers) {
            String npk = f.npkRatio() != null ? " (" + f.npkRatio() + ")" : "";
            events.add(new TimelineEvent(
                    f.appliedAt(),
                    "FERTILIZER",
                    "Fertilizer Applied: " + f.fertilizerName() + npk,
                    f.quantityValue() + " " + f.quantityUnit()));
        }

        for (IrrigationScheduleResponse ir : irrigations) {
            String qty = ir.waterAmountLiters() != null ? ir.waterAmountLiters() + " L" : "Scheduled";
            events.add(new TimelineEvent(
                    ir.scheduledDate(),
                    "IRRIGATION",
                    "Irrigation (" + ir.status() + ")",
                    qty + (ir.irrigationMethod() != null ? " via " + ir.irrigationMethod() : "")));
        }

        if (crop.getExpectedHarvestDate() != null) {
            events.add(new TimelineEvent(
                    crop.getExpectedHarvestDate(),
                    "EXPECTED_HARVEST",
                    "Expected Harvest Window",
                    "Status: " + crop.getStatus()));
        }

        if (crop.getActualHarvestDate() != null) {
            events.add(new TimelineEvent(
                    crop.getActualHarvestDate(),
                    "ACTUAL_HARVEST",
                    "Actual Harvest Recorded",
                    "Completed cycle"));
        }

        events.sort(Comparator.comparing(TimelineEvent::eventDate));
        return events;
    }

    private CropSummaryResponse toSummary(CropEntity crop) {
        return new CropSummaryResponse(
                crop.getId(),
                crop.getPlot().getId(),
                crop.getPlot().getPlotName(),
                crop.getMasterCrop() != null ? crop.getMasterCrop().getId() : null,
                crop.getCropName(),
                crop.getVariety(),
                crop.getPlantedAreaValue(),
                crop.getPlantedAreaUnit(),
                crop.getPlantingDate(),
                crop.getExpectedHarvestDate(),
                crop.getActualHarvestDate(),
                crop.getStatus(),
                crop.getGrowthStage(),
                crop.getUpdatedAt());
    }

    private FertilizerLogResponse toFertilizerResponse(FertilizerLogEntity log) {
        return new FertilizerLogResponse(
                log.getId(),
                log.getCrop().getId(),
                log.getFertilizerName(),
                log.getNpkRatio(),
                log.getQuantityValue(),
                log.getQuantityUnit(),
                log.getApplicationMethod(),
                log.getAppliedAt(),
                log.getNotes(),
                log.getCreatedAt());
    }

    private IrrigationScheduleResponse toIrrigationResponse(IrrigationScheduleEntity ir) {
        return new IrrigationScheduleResponse(
                ir.getId(),
                ir.getCrop().getId(),
                ir.getScheduledDate(),
                ir.getScheduledTime(),
                ir.getWaterAmountLiters(),
                ir.getIrrigationMethod(),
                ir.getStatus(),
                ir.getCompletedAt(),
                ir.getNotes(),
                ir.getCreatedAt());
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
