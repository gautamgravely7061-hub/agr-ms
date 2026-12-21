package com.agrms.backend.service;

import com.agrms.backend.dto.admin.*;
import com.agrms.backend.dto.common.PagedResponse;
import com.agrms.backend.entity.*;
import com.agrms.backend.entity.enums.*;
import com.agrms.backend.exception.DuplicateResourceException;
import com.agrms.backend.exception.ResourceNotFoundException;
import com.agrms.backend.repository.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final FarmerProfileRepository farmerProfileRepository;
    private final FarmPlotRepository farmPlotRepository;
    private final CropRepository cropRepository;
    private final MasterCropRepository masterCropRepository;
    private final SoilReferenceBenchmarkRepository soilBenchmarkRepository;
    private final DiseasePestReferenceRepository diseasePestRepository;
    private final RecommendationRepository recommendationRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;

    public AdminService(
            UserRepository userRepository,
            FarmerProfileRepository farmerProfileRepository,
            FarmPlotRepository farmPlotRepository,
            CropRepository cropRepository,
            MasterCropRepository masterCropRepository,
            SoilReferenceBenchmarkRepository soilBenchmarkRepository,
            DiseasePestReferenceRepository diseasePestRepository,
            RecommendationRepository recommendationRepository,
            RefreshTokenRepository refreshTokenRepository,
            AuditLogRepository auditLogRepository,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.farmerProfileRepository = farmerProfileRepository;
        this.farmPlotRepository = farmPlotRepository;
        this.cropRepository = cropRepository;
        this.masterCropRepository = masterCropRepository;
        this.soilBenchmarkRepository = soilBenchmarkRepository;
        this.diseasePestRepository = diseasePestRepository;
        this.recommendationRepository = recommendationRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.auditLogRepository = auditLogRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public AdminOverviewResponse getOverview() {
        return new AdminOverviewResponse(
                userRepository.countByRole(UserRole.FARMER),
                userRepository.countByRoleAndStatus(UserRole.FARMER, AccountStatus.ACTIVE),
                userRepository.countByRoleAndStatus(UserRole.FARMER, AccountStatus.SUSPENDED),
                userRepository.countByRoleAndStatus(UserRole.FARMER, AccountStatus.PENDING),
                cropRepository.count(),
                masterCropRepository.count(),
                soilBenchmarkRepository.count(),
                diseasePestRepository.count(),
                recommendationRepository.count(),
                recommendationRepository.countByFallbackTrue());
    }

    @Transactional(readOnly = true)
    public PagedResponse<AdminFarmerSummaryResponse> listFarmers(
            String search, AccountStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(50, Math.max(1, size)),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AdminFarmerSummaryResponse> mapped = farmerProfileRepository
                .searchFarmers(status, trimToNull(search), pageable)
                .map(this::toFarmerSummary);
        return PagedResponse.from(mapped);
    }

    @Transactional
    public AdminFarmerSummaryResponse updateFarmer(
            Long adminUserId, Long farmerUserId, AdminUpdateFarmerRequest request) {
        FarmerProfileEntity profile = requireFarmerByUserId(farmerUserId);
        UserEntity user = profile.getUser();

        profile.setFullName(request.fullName().trim());
        profile.setPhone(trimToNull(request.phone()));
        profile.setDistrict(trimToNull(request.district()));
        profile.setState(trimToNull(request.state()));
        if (request.country() != null && !request.country().isBlank()) {
            profile.setCountry(request.country().trim());
        }
        user.setStatus(request.status());
        user.setEmailVerified(request.emailVerified());
        if (request.status() == AccountStatus.SUSPENDED) {
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
        }

        userRepository.save(user);
        farmerProfileRepository.save(profile);
        auditService.record(
                userRepository.getReferenceById(adminUserId),
                "ADMIN_UPDATE_FARMER",
                "USER",
                String.valueOf(user.getId()),
                "{\"status\":\"" + user.getStatus() + "\",\"emailVerified\":" + user.isEmailVerified() + "}");
        return toFarmerSummary(profile);
    }

    @Transactional
    public AdminFarmerSummaryResponse updateFarmerStatus(
            Long adminUserId, Long farmerUserId, AdminFarmerStatusRequest request) {
        FarmerProfileEntity profile = requireFarmerByUserId(farmerUserId);
        UserEntity user = profile.getUser();
        user.setStatus(request.status());
        if (request.emailVerified() != null) {
            user.setEmailVerified(request.emailVerified());
        }
        if (request.status() == AccountStatus.SUSPENDED) {
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
        }
        userRepository.save(user);

        auditService.record(
                userRepository.getReferenceById(adminUserId),
                "ADMIN_CHANGE_FARMER_STATUS",
                "USER",
                String.valueOf(user.getId()),
                "{\"status\":\"" + user.getStatus() + "\"}");
        return toFarmerSummary(profile);
    }

    @Transactional
    public void deleteFarmer(Long adminUserId, Long farmerUserId) {
        FarmerProfileEntity profile = requireFarmerByUserId(farmerUserId);
        UserEntity user = profile.getUser();
        String deletedEmail = user.getEmail();

        auditService.record(
                userRepository.getReferenceById(adminUserId),
                "ADMIN_DELETE_FARMER",
                "USER",
                String.valueOf(user.getId()),
                "{\"deletedEmail\":\"" + deletedEmail + "\"}");
        userRepository.delete(user);
    }

    @Transactional(readOnly = true)
    public List<AdminMasterCropResponse> listAllMasterCrops() {
        return masterCropRepository.findAllByOrderByCropNameAsc()
                .stream()
                .map(this::toMasterCropResponse)
                .toList();
    }

    @Transactional
    public AdminMasterCropResponse createMasterCrop(Long adminUserId, AdminMasterCropRequest request) {
        validateMinMax("pH", request.idealPhMin(), request.idealPhMax());
        validateMinMax("Temperature", request.idealTempMinC(), request.idealTempMaxC());
        String name = request.cropName().trim();
        if (masterCropRepository.existsByCropNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Master crop '" + name + "' already exists.");
        }

        MasterCropEntity entity = new MasterCropEntity();
        entity.setCropName(name);
        entity.setCreatedBy(userRepository.getReferenceById(adminUserId));
        applyMasterCropFields(entity, request);
        MasterCropEntity saved = masterCropRepository.save(entity);

        auditService.record(
                userRepository.getReferenceById(adminUserId),
                "ADMIN_CREATE_MASTER_CROP",
                "MASTER_CROP",
                String.valueOf(saved.getId()),
                null);
        return toMasterCropResponse(saved);
    }

    @Transactional
    public AdminMasterCropResponse updateMasterCrop(
            Long adminUserId, Long id, AdminMasterCropRequest request) {
        validateMinMax("pH", request.idealPhMin(), request.idealPhMax());
        validateMinMax("Temperature", request.idealTempMinC(), request.idealTempMaxC());
        MasterCropEntity entity = masterCropRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Master crop not found."));

        String name = request.cropName().trim();
        masterCropRepository.findByCropNameIgnoreCase(name).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Master crop '" + name + "' already exists.");
            }
        });

        entity.setCropName(name);
        applyMasterCropFields(entity, request);
        MasterCropEntity saved = masterCropRepository.save(entity);

        auditService.record(
                userRepository.getReferenceById(adminUserId),
                "ADMIN_UPDATE_MASTER_CROP",
                "MASTER_CROP",
                String.valueOf(saved.getId()),
                null);
        return toMasterCropResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<AdminDiseasePestResponse> listAllDiseasesPests() {
        return diseasePestRepository.findAllByOrderByEntryTypeAscNameAsc()
                .stream()
                .map(this::toDiseasePestResponse)
                .toList();
    }

    @Transactional
    public AdminDiseasePestResponse createDiseasePest(Long adminUserId, AdminDiseasePestRequest request) {
        DiseasePestReferenceEntity entity = new DiseasePestReferenceEntity();
        entity.setCreatedBy(userRepository.getReferenceById(adminUserId));
        applyDiseasePestFields(entity, request);
        DiseasePestReferenceEntity saved = diseasePestRepository.save(entity);

        auditService.record(
                userRepository.getReferenceById(adminUserId),
                "ADMIN_CREATE_DISEASE_PEST",
                "DISEASE_PEST_REF",
                String.valueOf(saved.getId()),
                null);
        return toDiseasePestResponse(saved);
    }

    @Transactional
    public AdminDiseasePestResponse updateDiseasePest(
            Long adminUserId, Long id, AdminDiseasePestRequest request) {
        DiseasePestReferenceEntity entity = diseasePestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Disease/pest reference entry not found."));
        applyDiseasePestFields(entity, request);
        DiseasePestReferenceEntity saved = diseasePestRepository.save(entity);

        auditService.record(
                userRepository.getReferenceById(adminUserId),
                "ADMIN_UPDATE_DISEASE_PEST",
                "DISEASE_PEST_REF",
                String.valueOf(saved.getId()),
                null);
        return toDiseasePestResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<AdminRecommendationAuditResponse> listRecommendationsAudit(
            RecommendationType recType, Boolean fallbackOnly, int page, int size) {
        PageRequest pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(50, Math.max(1, size)),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<AdminRecommendationAuditResponse> mapped = recommendationRepository
                .searchForAdmin(recType, fallbackOnly, pageable)
                .map(r -> new AdminRecommendationAuditResponse(
                        r.getId(),
                        r.getFarmer().getId(),
                        r.getFarmer().getFullName(),
                        r.getFarmer().getUser().getEmail(),
                        r.getRecType(),
                        r.getPlot() != null ? r.getPlot().getPlotName() : null,
                        r.getCrop() != null ? r.getCrop().getCropName() : null,
                        r.getSummaryText(),
                        r.getModelVersion(),
                        r.isFallback(),
                        r.getInputSnapshotJson(),
                        r.getOutputJson(),
                        r.getWarningsText(),
                        r.getCreatedAt()));
        return PagedResponse.from(mapped);
    }

    @Transactional(readOnly = true)
    public PagedResponse<AdminAuditLogResponse> listAuditLogs(int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        Page<AdminAuditLogResponse> mapped = auditLogRepository
                .findAllWithActorOrderByCreatedAtDesc(pageable)
                .map(a -> new AdminAuditLogResponse(
                        a.getId(),
                        a.getActorUser() != null ? a.getActorUser().getId() : null,
                        a.getActorUser() != null ? a.getActorUser().getEmail() : "SYSTEM",
                        a.getAction(),
                        a.getEntityType(),
                        a.getEntityId(),
                        a.getDetailsJson(),
                        a.getCreatedAt()));
        return PagedResponse.from(mapped);
    }

    private FarmerProfileEntity requireFarmerByUserId(Long farmerUserId) {
        FarmerProfileEntity profile = farmerProfileRepository.findByUserId(farmerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));
        if (profile.getUser().getRole() != UserRole.FARMER) {
            throw new IllegalArgumentException("Target user is not a farmer account.");
        }
        return profile;
    }

    private AdminFarmerSummaryResponse toFarmerSummary(FarmerProfileEntity fp) {
        UserEntity u = fp.getUser();
        long plots = farmPlotRepository.countByFarmerId(fp.getId());
        long totalCrops = cropRepository.countByFarmerId(fp.getId());
        long activeCrops = cropRepository.countByFarmerIdAndStatus(fp.getId(), CropStatus.ACTIVE);
        long recs = recommendationRepository.countByFarmerId(fp.getId());

        return new AdminFarmerSummaryResponse(
                u.getId(),
                fp.getId(),
                u.getEmail(),
                fp.getFullName(),
                fp.getPhone(),
                fp.getDistrict(),
                fp.getState(),
                fp.getCountry(),
                u.getStatus(),
                u.isEmailVerified(),
                u.getLastLoginAt(),
                u.getCreatedAt(),
                plots,
                totalCrops,
                activeCrops,
                recs);
    }

    private void applyMasterCropFields(MasterCropEntity entity, AdminMasterCropRequest req) {
        entity.setScientificName(trimToNull(req.scientificName()));
        entity.setCategory(trimToNull(req.category()));
        entity.setTypicalSeason(trimToNull(req.typicalSeason()));
        entity.setIdealPhMin(req.idealPhMin());
        entity.setIdealPhMax(req.idealPhMax());
        entity.setIdealTempMinC(req.idealTempMinC());
        entity.setIdealTempMaxC(req.idealTempMaxC());
        entity.setWaterRequirement(trimToNull(req.waterRequirement()));
        entity.setTypicalDurationDays(req.typicalDurationDays());
        entity.setCultivationGuidelines(trimToNull(req.cultivationGuidelines()));
        if (req.active() != null) {
            entity.setActive(req.active());
        }
    }

    private AdminMasterCropResponse toMasterCropResponse(MasterCropEntity m) {
        return new AdminMasterCropResponse(
                m.getId(),
                m.getCropName(),
                m.getScientificName(),
                m.getCategory(),
                m.getTypicalSeason(),
                m.getIdealPhMin(),
                m.getIdealPhMax(),
                m.getIdealTempMinC(),
                m.getIdealTempMaxC(),
                m.getWaterRequirement(),
                m.getTypicalDurationDays(),
                m.getCultivationGuidelines(),
                m.isActive());
    }

    private void applyDiseasePestFields(DiseasePestReferenceEntity entity, AdminDiseasePestRequest req) {
        entity.setEntryType(req.entryType());
        entity.setName(req.name().trim());
        entity.setAffectedCrops(trimToNull(req.affectedCrops()));
        entity.setSymptoms(trimToNull(req.symptoms()));
        entity.setPreventiveMeasures(trimToNull(req.preventiveMeasures()));
        entity.setCorrectiveMeasures(trimToNull(req.correctiveMeasures()));
        entity.setSeverityLevel(trimToNull(req.severityLevel()));
        if (req.active() != null) {
            entity.setActive(req.active());
        }
    }

    private AdminDiseasePestResponse toDiseasePestResponse(DiseasePestReferenceEntity d) {
        return new AdminDiseasePestResponse(
                d.getId(),
                d.getEntryType(),
                d.getName(),
                d.getAffectedCrops(),
                d.getSymptoms(),
                d.getPreventiveMeasures(),
                d.getCorrectiveMeasures(),
                d.getSeverityLevel(),
                d.isActive());
    }

    private void validateMinMax(String label, BigDecimal min, BigDecimal max) {
        if (min != null && max != null && min.compareTo(max) > 0) {
            throw new IllegalArgumentException(label + " minimum cannot exceed maximum.");
        }
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
