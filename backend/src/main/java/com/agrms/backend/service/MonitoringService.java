package com.agrms.backend.service;

import com.agrms.backend.dto.monitoring.*;
import com.agrms.backend.entity.*;
import com.agrms.backend.entity.enums.DiseasePestEntryType;
import com.agrms.backend.entity.enums.UserRole;
import com.agrms.backend.exception.ResourceNotFoundException;
import com.agrms.backend.repository.*;
import com.agrms.backend.service.ImageStorageService.StoredFileMetadata;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MonitoringService {

    private final CropRepository cropRepository;
    private final CropMonitoringLogRepository monitoringLogRepository;
    private final CropImageRepository cropImageRepository;
    private final DiseasePestReferenceRepository diseasePestReferenceRepository;
    private final ImageStorageService imageStorageService;

    public MonitoringService(
            CropRepository cropRepository,
            CropMonitoringLogRepository monitoringLogRepository,
            CropImageRepository cropImageRepository,
            DiseasePestReferenceRepository diseasePestReferenceRepository,
            ImageStorageService imageStorageService) {
        this.cropRepository = cropRepository;
        this.monitoringLogRepository = monitoringLogRepository;
        this.cropImageRepository = cropImageRepository;
        this.diseasePestReferenceRepository = diseasePestReferenceRepository;
        this.imageStorageService = imageStorageService;
    }

    @Transactional(readOnly = true)
    public List<MonitoringLogResponse> listCropMonitoring(Long userId, Long cropId) {
        CropEntity crop = cropRepository.findByIdAndFarmerUserId(cropId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop record not found."));

        List<CropMonitoringLogEntity> logs =
                monitoringLogRepository.findByCropIdOrderByObservedAtDescIdDesc(crop.getId());
        if (logs.isEmpty()) {
            return List.of();
        }

        List<Long> logIds = logs.stream().map(CropMonitoringLogEntity::getId).toList();
        Map<Long, List<CropImageResponse>> imagesByLog = cropImageRepository
                .findByMonitoringLogIdInOrderByUploadedAtDesc(logIds)
                .stream()
                .collect(Collectors.groupingBy(
                        img -> img.getMonitoringLog().getId(),
                        Collectors.mapping(this::toImageResponse, Collectors.toList())));

        return logs.stream()
                .map(log -> toLogResponse(log, imagesByLog.getOrDefault(log.getId(), List.of())))
                .toList();
    }

    @Transactional
    public MonitoringLogResponse addMonitoringLog(Long userId, Long cropId, MonitoringLogRequest request) {
        CropEntity crop = cropRepository.findByIdAndFarmerUserId(cropId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop record not found."));

        DiseasePestReferenceEntity ref = null;
        if (request.diseaseRefId() != null) {
            ref = diseasePestReferenceRepository.findById(request.diseaseRefId())
                    .orElseThrow(() -> new ResourceNotFoundException("Disease/pest reference entry not found."));
        }

        CropMonitoringLogEntity log = new CropMonitoringLogEntity();
        log.setCrop(crop);
        log.setGrowthStage(trimToNull(request.growthStage()));
        log.setHealthStatus(request.healthStatus());
        log.setDiseaseRef(ref);
        log.setDiseaseObserved(trimToNull(request.diseaseObserved()));
        log.setPestObserved(trimToNull(request.pestObserved()));
        log.setSoilMoisturePct(request.soilMoisturePct());
        log.setActionTaken(trimToNull(request.actionTaken()));
        log.setObservedAt(request.observedAt());
        log.setNotes(trimToNull(request.notes()));

        CropMonitoringLogEntity saved = monitoringLogRepository.save(log);
        return toLogResponse(saved, List.of());
    }

    @Transactional
    public void deleteMonitoringLog(Long userId, Long cropId, Long logId) {
        CropEntity crop = cropRepository.findByIdAndFarmerUserId(cropId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop record not found."));
        CropMonitoringLogEntity log = monitoringLogRepository
                .findByIdAndCropFarmerUserId(logId, userId)
                .filter(l -> l.getCrop().getId().equals(crop.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Monitoring log not found."));

        List<CropImageEntity> images = cropImageRepository.findByMonitoringLogIdOrderByUploadedAtDesc(log.getId());
        for (CropImageEntity img : images) {
            imageStorageService.deleteIfExists(img.getRelativePath());
        }
        monitoringLogRepository.delete(log);
    }

    @Transactional
    public CropImageResponse uploadMonitoringImage(
            Long userId, Long logId, MultipartFile file, String caption) {
        CropMonitoringLogEntity log = monitoringLogRepository.findByIdAndCropFarmerUserId(logId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Monitoring log not found."));

        FarmerProfileEntity farmer = log.getCrop().getFarmer();
        StoredFileMetadata stored = imageStorageService.storeCropImage(file, farmer.getId());

        CropImageEntity image = new CropImageEntity();
        image.setMonitoringLog(log);
        image.setFarmer(farmer);
        image.setStorageKey(stored.storageKey());
        image.setRelativePath(stored.relativePath());
        image.setOriginalFilename(stored.originalFilename());
        image.setContentType(stored.contentType());
        image.setFileSizeBytes(stored.fileSizeBytes());
        image.setCaption(trimToNull(caption));

        return toImageResponse(cropImageRepository.save(image));
    }

    @Transactional(readOnly = true)
    public AuthorizedImageResource loadAuthorizedImage(Long userId, UserRole role, Long imageId) {
        CropImageEntity image = (role == UserRole.ADMIN)
                ? cropImageRepository.findById(imageId)
                        .orElseThrow(() -> new ResourceNotFoundException("Crop image not found."))
                : cropImageRepository.findByIdAndFarmerUserId(imageId, userId)
                        .orElseThrow(() -> new ResourceNotFoundException("Crop image not found."));

        Resource resource = imageStorageService.loadAsResource(image.getRelativePath());
        return new AuthorizedImageResource(resource, image.getContentType(), image.getOriginalFilename());
    }

    @Transactional
    public void deleteImage(Long userId, Long imageId) {
        CropImageEntity image = cropImageRepository.findByIdAndFarmerUserId(imageId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop image not found."));
        imageStorageService.deleteIfExists(image.getRelativePath());
        cropImageRepository.delete(image);
    }

    @Transactional(readOnly = true)
    public List<DiseasePestReferenceResponse> searchDiseasePestReference(
            DiseasePestEntryType entryType, String search) {
        return diseasePestReferenceRepository.searchActive(entryType, trimToNull(search))
                .stream()
                .map(d -> new DiseasePestReferenceResponse(
                        d.getId(),
                        d.getEntryType(),
                        d.getName(),
                        d.getAffectedCrops(),
                        d.getSymptoms(),
                        d.getPreventiveMeasures(),
                        d.getCorrectiveMeasures(),
                        d.getSeverityLevel()))
                .toList();
    }

    private MonitoringLogResponse toLogResponse(CropMonitoringLogEntity log, List<CropImageResponse> images) {
        return new MonitoringLogResponse(
                log.getId(),
                log.getCrop().getId(),
                log.getCrop().getCropName(),
                log.getGrowthStage(),
                log.getHealthStatus(),
                log.getDiseaseRef() != null ? log.getDiseaseRef().getId() : null,
                log.getDiseaseRef() != null ? log.getDiseaseRef().getName() : null,
                log.getDiseaseObserved(),
                log.getPestObserved(),
                log.getSoilMoisturePct(),
                log.getActionTaken(),
                log.getObservedAt(),
                log.getNotes(),
                images,
                log.getCreatedAt());
    }

    private CropImageResponse toImageResponse(CropImageEntity img) {
        return new CropImageResponse(
                img.getId(),
                img.getMonitoringLog().getId(),
                img.getOriginalFilename(),
                img.getContentType(),
                img.getFileSizeBytes(),
                img.getCaption(),
                img.getUploadedAt(),
                "/images/" + img.getId());
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public record AuthorizedImageResource(Resource resource, String contentType, String originalFilename) {}
}
