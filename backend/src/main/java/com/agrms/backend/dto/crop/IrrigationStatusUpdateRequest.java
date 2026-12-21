package com.agrms.backend.dto.crop;

import com.agrms.backend.entity.enums.IrrigationStatus;
import jakarta.validation.constraints.NotNull;

public record IrrigationStatusUpdateRequest(
        @NotNull(message = "Status is required")
        IrrigationStatus status) {}
