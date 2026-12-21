package com.agrms.backend.dto.crop;

import com.agrms.backend.entity.enums.IrrigationStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record IrrigationScheduleResponse(
        Long id,
        Long cropId,
        LocalDate scheduledDate,
        LocalTime scheduledTime,
        BigDecimal waterAmountLiters,
        String irrigationMethod,
        IrrigationStatus status,
        Instant completedAt,
        String notes,
        Instant createdAt) {}
