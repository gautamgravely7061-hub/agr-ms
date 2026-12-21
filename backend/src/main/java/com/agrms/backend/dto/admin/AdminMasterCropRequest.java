package com.agrms.backend.dto.admin;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record AdminMasterCropRequest(
        @NotBlank(message = "Crop name is required")
        @Size(max = 120)
        String cropName,

        @Size(max = 150) String scientificName,
        @Size(max = 60) String category,
        @Size(max = 40) String typicalSeason,
        @DecimalMin("0.0") @DecimalMax("14.0") BigDecimal idealPhMin,
        @DecimalMin("0.0") @DecimalMax("14.0") BigDecimal idealPhMax,
        @DecimalMin("-20.0") @DecimalMax("60.0") BigDecimal idealTempMinC,
        @DecimalMin("-20.0") @DecimalMax("60.0") BigDecimal idealTempMaxC,
        @Size(max = 40) String waterRequirement,
        @Min(1) Integer typicalDurationDays,
        String cultivationGuidelines,
        Boolean active) {}
