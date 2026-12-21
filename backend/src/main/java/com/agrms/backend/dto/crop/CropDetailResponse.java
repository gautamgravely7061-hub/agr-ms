package com.agrms.backend.dto.crop;

import com.agrms.backend.entity.enums.AreaUnit;
import com.agrms.backend.entity.enums.CropStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record CropDetailResponse(
        Long id,
        Long plotId,
        String plotName,
        Long masterCropId,
        String cropName,
        String variety,
        BigDecimal plantedAreaValue,
        AreaUnit plantedAreaUnit,
        LocalDate plantingDate,
        LocalDate expectedHarvestDate,
        LocalDate actualHarvestDate,
        CropStatus status,
        String growthStage,
        String notes,
        Instant createdAt,
        Instant updatedAt,
        List<FertilizerLogResponse> fertilizerLogs,
        List<IrrigationScheduleResponse> irrigationSchedules,
        List<TimelineEvent> timeline) {

    public record TimelineEvent(
            LocalDate eventDate,
            String eventType,
            String title,
            String detail) {}
}
