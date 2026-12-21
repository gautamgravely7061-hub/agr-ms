package com.agrms.backend.dto.plot;

import com.agrms.backend.entity.enums.AreaUnit;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record FarmPlotRequest(
        @NotBlank(message = "Plot name is required")
        @Size(max = 120, message = "Plot name must not exceed 120 characters")
        String plotName,

        @NotNull(message = "Area value is required")
        @DecimalMin(value = "0.01", message = "Area value must be greater than 0")
        BigDecimal areaValue,

        @NotNull(message = "Area unit is required")
        AreaUnit areaUnit,

        @DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
        @DecimalMax(value = "90.0", message = "Latitude must be <= 90")
        BigDecimal latitude,

        @DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
        @DecimalMax(value = "180.0", message = "Longitude must be <= 180")
        BigDecimal longitude,

        @Size(max = 60, message = "Irrigation source must not exceed 60 characters")
        String irrigationSource,

        String notes) {}
