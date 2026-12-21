package com.agrms.backend.service;

import com.agrms.backend.dto.report.CropReportResponse;
import com.agrms.backend.dto.report.CropReportResponse.CropReportRow;
import com.agrms.backend.entity.*;
import com.agrms.backend.entity.enums.CropStatus;
import com.agrms.backend.entity.enums.IrrigationStatus;
import com.agrms.backend.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final CropRepository cropRepository;
    private final FertilizerLogRepository fertilizerLogRepository;
    private final IrrigationScheduleRepository irrigationScheduleRepository;
    private final CropMonitoringLogRepository monitoringLogRepository;

    public ReportService(
            CropRepository cropRepository,
            FertilizerLogRepository fertilizerLogRepository,
            IrrigationScheduleRepository irrigationScheduleRepository,
            CropMonitoringLogRepository monitoringLogRepository) {
        this.cropRepository = cropRepository;
        this.fertilizerLogRepository = fertilizerLogRepository;
        this.irrigationScheduleRepository = irrigationScheduleRepository;
        this.monitoringLogRepository = monitoringLogRepository;
    }

    @Transactional(readOnly = true)
    public CropReportResponse generateCropReport(
            Long userId, LocalDate fromDate, LocalDate toDate, CropStatus status, Long plotId) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("fromDate cannot be after toDate.");
        }

        List<CropEntity> crops = cropRepository.findForReport(userId, status, plotId, fromDate, toDate);
        List<CropReportRow> rows = new ArrayList<>();

        long activeCount = 0;
        long harvestedCount = 0;
        long totalFertApps = 0;
        long totalIrrigSchedules = 0;
        long totalMonitoring = 0;

        for (CropEntity crop : crops) {
            if (crop.getStatus() == CropStatus.ACTIVE) activeCount++;
            if (crop.getStatus() == CropStatus.HARVESTED) harvestedCount++;

            List<FertilizerLogEntity> ferts =
                    fertilizerLogRepository.findByCropIdOrderByAppliedAtDescCreatedAtDesc(crop.getId());
            BigDecimal fertQtySum = ferts.stream()
                    .map(FertilizerLogEntity::getQuantityValue)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            List<IrrigationScheduleEntity> irrigs =
                    irrigationScheduleRepository.findByCropIdOrderByScheduledDateAscIdAsc(crop.getId());
            long completedIrrig = irrigs.stream()
                    .filter(i -> i.getStatus() == IrrigationStatus.COMPLETED)
                    .count();

            List<CropMonitoringLogEntity> logs =
                    monitoringLogRepository.findByCropIdOrderByObservedAtDescIdDesc(crop.getId());
            long diseaseOrPestCount = logs.stream()
                    .filter(l -> l.getDiseaseRef() != null
                            || (l.getDiseaseObserved() != null && !l.getDiseaseObserved().isBlank())
                            || (l.getPestObserved() != null && !l.getPestObserved().isBlank()))
                    .count();

            totalFertApps += ferts.size();
            totalIrrigSchedules += irrigs.size();
            totalMonitoring += logs.size();

            rows.add(new CropReportRow(
                    crop.getId(),
                    crop.getCropName(),
                    crop.getVariety(),
                    crop.getPlot().getPlotName(),
                    crop.getPlantedAreaValue(),
                    crop.getPlantedAreaUnit(),
                    crop.getPlantingDate(),
                    crop.getExpectedHarvestDate(),
                    crop.getActualHarvestDate(),
                    crop.getStatus(),
                    crop.getGrowthStage(),
                    ferts.size(),
                    fertQtySum,
                    irrigs.size(),
                    completedIrrig,
                    logs.size(),
                    diseaseOrPestCount));
        }

        return new CropReportResponse(
                rows.size(),
                activeCount,
                harvestedCount,
                totalFertApps,
                totalIrrigSchedules,
                totalMonitoring,
                rows);
    }

    @Transactional(readOnly = true)
    public String exportCropReportCsv(
            Long userId, LocalDate fromDate, LocalDate toDate, CropStatus status, Long plotId) {
        CropReportResponse report = generateCropReport(userId, fromDate, toDate, status, plotId);
        StringBuilder sb = new StringBuilder();
        sb.append("Crop ID,Crop Name,Variety,Plot,Area,Unit,Planting Date,Expected Harvest,Actual Harvest,Status,Growth Stage,Fertilizer Apps,Total Fertilizer Qty,Irrigation Schedules,Completed Irrigations,Monitoring Logs,Disease/Pest Observations\n");

        for (CropReportRow r : report.rows()) {
            sb.append(csvCell(r.cropId())).append(',')
                    .append(csvCell(r.cropName())).append(',')
                    .append(csvCell(r.variety())).append(',')
                    .append(csvCell(r.plotName())).append(',')
                    .append(csvCell(r.plantedAreaValue())).append(',')
                    .append(csvCell(r.plantedAreaUnit())).append(',')
                    .append(csvCell(r.plantingDate())).append(',')
                    .append(csvCell(r.expectedHarvestDate())).append(',')
                    .append(csvCell(r.actualHarvestDate())).append(',')
                    .append(csvCell(r.status())).append(',')
                    .append(csvCell(r.growthStage())).append(',')
                    .append(csvCell(r.fertilizerApplicationsCount())).append(',')
                    .append(csvCell(r.totalFertilizerQuantity())).append(',')
                    .append(csvCell(r.irrigationSchedulesCount())).append(',')
                    .append(csvCell(r.completedIrrigationsCount())).append(',')
                    .append(csvCell(r.monitoringLogsCount())).append(',')
                    .append(csvCell(r.diseaseOrPestObservationsCount())).append('\n');
        }
        return sb.toString();
    }

    private String csvCell(Object raw) {
        if (raw == null) {
            return "";
        }
        String str = String.valueOf(raw);
        if (!str.isEmpty()) {
            char first = str.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                str = "'" + str;
            }
        }
        if (str.contains(",") || str.contains("\"") || str.contains("\n") || str.contains("\r")) {
            return "\"" + str.replace("\"", "\"\"") + "\"";
        }
        return str;
    }
}
