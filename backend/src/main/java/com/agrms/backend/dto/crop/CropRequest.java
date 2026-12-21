package com.agrms.backend.dto.crop;

import com.agrms.backend.entity.enums.AreaUnit;
import com.agrms.backend.entity.enums.CropStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CropRequest(
        @NotNull(message = "Plot is required")
        Long plotId,

        Long masterCropId,

        @NotBlank(message = "Crop name is required")
        @Size(max = 120, message = "Crop name must not exceed 120 characters")
        String cropName,

        @Size(max = 120, message = "Variety must not exceed 120 characters")
        String variety,

        @NotNull(message = "Planted area value is required")
        @DecimalMin(value = "0.01", message = "Planted area must be greater than 0")
        BigDecimal plantedAreaValue,

        @NotNull(message = "Planted area unit is required")
        AreaUnit plantedAreaUnit,

        @NotNull(message = "Planting date is required")
        LocalDate plantingDate,

        LocalDate expectedHarvestDate,
        LocalDate actualHarvestDate,

        @NotNull(message = "Crop status is required")
        CropStatus status,

        @Size(max = 60, message = "Growth stage must not exceed 60 characters")
        String growthStage,

        String notes) {}
