package com.agrms.backend.dto.report;

import com.agrms.backend.entity.enums.AreaUnit;
import com.agrms.backend.entity.enums.CropStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CropReportResponse(
        int totalCrops,
        long activeCrops,
        long harvestedCrops,
        long totalFertilizerApplications,
        long totalIrrigationSchedules,
        long totalMonitoringLogs,
        List<CropReportRow> rows) {

    public record CropReportRow(
            Long cropId,
            String cropName,
            String variety,
            String plotName,
            BigDecimal plantedAreaValue,
            AreaUnit plantedAreaUnit,
            LocalDate plantingDate,
            LocalDate expectedHarvestDate,
            LocalDate actualHarvestDate,
            CropStatus status,
            String growthStage,
            long fertilizerApplicationsCount,
            BigDecimal totalFertilizerQuantity,
            long irrigationSchedulesCount,
            long completedIrrigationsCount,
            long monitoringLogsCount,
            long diseaseOrPestObservationsCount) {}
}
