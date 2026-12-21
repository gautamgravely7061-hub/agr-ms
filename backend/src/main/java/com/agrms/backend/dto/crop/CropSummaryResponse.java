package com.agrms.backend.dto.crop;

import com.agrms.backend.entity.enums.AreaUnit;
import com.agrms.backend.entity.enums.CropStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record CropSummaryResponse(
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
        Instant updatedAt) {}
