package com.agrms.backend.service;

import com.agrms.backend.dto.dashboard.FarmerDashboardResponse;
import com.agrms.backend.dto.dashboard.FarmerDashboardResponse.*;
import com.agrms.backend.entity.*;
import com.agrms.backend.entity.enums.CropStatus;
import com.agrms.backend.exception.ResourceNotFoundException;
import com.agrms.backend.repository.*;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FarmerDashboardService {

    private final FarmerProfileRepository farmerProfileRepository;
    private final FarmPlotRepository farmPlotRepository;
    private final CropRepository cropRepository;
    private final SoilReadingRepository soilReadingRepository;
    private final WeatherSnapshotRepository weatherSnapshotRepository;
    private final WeatherAlertRepository weatherAlertRepository;
    private final RecommendationRepository recommendationRepository;
    private final NotificationRepository notificationRepository;

    public FarmerDashboardService(
            FarmerProfileRepository farmerProfileRepository,
            FarmPlotRepository farmPlotRepository,
            CropRepository cropRepository,
            SoilReadingRepository soilReadingRepository,
            WeatherSnapshotRepository weatherSnapshotRepository,
            WeatherAlertRepository weatherAlertRepository,
            RecommendationRepository recommendationRepository,
            NotificationRepository notificationRepository) {
        this.farmerProfileRepository = farmerProfileRepository;
        this.farmPlotRepository = farmPlotRepository;
        this.cropRepository = cropRepository;
        this.soilReadingRepository = soilReadingRepository;
        this.weatherSnapshotRepository = weatherSnapshotRepository;
        this.weatherAlertRepository = weatherAlertRepository;
        this.recommendationRepository = recommendationRepository;
        this.notificationRepository = notificationRepository;
    }

    @Transactional(readOnly = true)
    public FarmerDashboardResponse getDashboard(Long userId) {
        FarmerProfileEntity farmer = farmerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer profile not found."));

        Long farmerId = farmer.getId();
        long totalPlots = farmPlotRepository.countByFarmerId(farmerId);
        List<Object[]> cropCountRows = cropRepository.summarizeCountsByFarmerId(farmerId);
        long totalCrops = cropCountRows.isEmpty() ? 0L : ((Number) cropCountRows.get(0)[0]).longValue();
        long activeCrops = cropCountRows.isEmpty() || cropCountRows.get(0)[1] == null
                ? 0L
                : ((Number) cropCountRows.get(0)[1]).longValue();
        long unreadNotifications = notificationRepository.countByUserIdAndReadFalse(userId);

        long activeAlerts = weatherAlertRepository.countByFarmerIdAndAcknowledgedAtIsNull(farmerId);
        WeatherSummary weatherSummary = weatherSnapshotRepository
                .findTopByFarmerIdOrderByFetchedAtDesc(farmerId)
                .map(ws -> new WeatherSummary(
                        ws.getProviderName(),
                        ws.getTempCurrentC(),
                        ws.getTempMinC(),
                        ws.getTempMaxC(),
                        ws.getHumidityPct(),
                        ws.getRainfallMm(),
                        ws.getWindSpeedKmh(),
                        ws.getConditionSummary(),
                        ws.getFetchedAt(),
                        activeAlerts,
                        "DEMO_SEED".equalsIgnoreCase(ws.getProviderName())))
                .orElse(null);

        SoilStatusSummary soilSummary = soilReadingRepository
                .findLatestByFarmerIdWithPlot(farmerId, PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .map(sr -> new SoilStatusSummary(
                        sr.getSoilProfile().getPlot().getPlotName(),
                        sr.getSoilProfile().getSoilType(),
                        sr.getPh(),
                        sr.getNitrogenKgHa(),
                        sr.getPhosphorusKgHa(),
                        sr.getPotassiumKgHa(),
                        sr.getMoisturePct(),
                        sr.getSource(),
                        sr.getMeasuredAt()))
                .orElse(null);

        RecommendationSummary recSummary = recommendationRepository
                .findTopByFarmerIdOrderByCreatedAtDesc(farmerId)
                .map(rec -> new RecommendationSummary(
                        rec.getId(),
                        rec.getRecType(),
                        rec.getSummaryText(),
                        rec.getModelVersion(),
                        rec.isFallback(),
                        rec.getWarningsText(),
                        rec.getCreatedAt()))
                .orElse(null);

        List<RecentCropSummary> recentCrops = cropRepository
                .findRecentByFarmerIdWithPlot(farmerId, PageRequest.of(0, 5))
                .stream()
                .map(c -> new RecentCropSummary(
                        c.getId(),
                        c.getCropName(),
                        c.getVariety(),
                        c.getPlot().getPlotName(),
                        c.getStatus(),
                        c.getPlantingDate()))
                .toList();

        boolean locationConfigured = farmer.getLatitude() != null && farmer.getLongitude() != null;

        return new FarmerDashboardResponse(
                farmer.getFullName(),
                farmer.getDistrict(),
                farmer.getState(),
                locationConfigured,
                totalPlots,
                totalCrops,
                activeCrops,
                unreadNotifications,
                weatherSummary,
                soilSummary,
                recSummary,
                recentCrops);
    }
}
