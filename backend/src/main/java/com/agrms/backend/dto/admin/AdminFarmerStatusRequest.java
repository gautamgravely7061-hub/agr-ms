package com.agrms.backend.dto.admin;

import com.agrms.backend.entity.enums.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record AdminFarmerStatusRequest(
        @NotNull(message = "Status is required")
        AccountStatus status,
        Boolean emailVerified) {}
