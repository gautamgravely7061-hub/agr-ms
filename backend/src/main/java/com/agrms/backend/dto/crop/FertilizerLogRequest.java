package com.agrms.backend.dto.crop;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record FertilizerLogRequest(
        @NotBlank(message = "Fertilizer name is required")
        @Size(max = 120)
        String fertilizerName,

        @Size(max = 30)
        String npkRatio,

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.01", message = "Quantity must be greater than 0")
        BigDecimal quantityValue,

        @NotBlank(message = "Unit is required")
        @Size(max = 20)
        String quantityUnit,

        @Size(max = 60)
        String applicationMethod,

        @NotNull(message = "Applied date is required")
        LocalDate appliedAt,

        String notes) {}
