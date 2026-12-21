package com.agrms.backend.dto.admin;

import com.agrms.backend.entity.enums.AccountStatus;
import java.time.Instant;

public record AdminFarmerSummaryResponse(
        Long userId,
        Long farmerProfileId,
        String email,
        String fullName,
        String phone,
        String district,
        String state,
        String country,
        AccountStatus status,
        boolean emailVerified,
        Instant lastLoginAt,
        Instant createdAt,
        long totalPlots,
        long totalCrops,
        long activeCrops,
        long totalRecommendations) {}
