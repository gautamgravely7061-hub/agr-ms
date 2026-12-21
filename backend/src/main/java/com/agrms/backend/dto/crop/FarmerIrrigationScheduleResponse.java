package com.agrms.backend.dto.crop;

import com.agrms.backend.entity.enums.IrrigationStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record FarmerIrrigationScheduleResponse(
        Long id,
        Long cropId,
        String cropName,
        Long plotId,
        String plotName,
        LocalDate scheduledDate,
        LocalTime scheduledTime,
        BigDecimal waterAmountLiters,
        String irrigationMethod,
        IrrigationStatus status,
        Instant completedAt,
        String notes,
        Instant createdAt) {}
