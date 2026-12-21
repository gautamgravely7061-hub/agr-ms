package com.agrms.backend.dto.crop;

import com.agrms.backend.entity.enums.IrrigationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record IrrigationScheduleRequest(
        @NotNull(message = "Scheduled date is required")
        LocalDate scheduledDate,

        LocalTime scheduledTime,

        @DecimalMin(value = "0.01", message = "Water amount must be greater than 0")
        BigDecimal waterAmountLiters,

        @Size(max = 60)
        String irrigationMethod,

        IrrigationStatus status,
        String notes) {}
