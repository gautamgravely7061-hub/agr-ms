package com.agrms.backend.dto.profile;

import com.agrms.backend.entity.enums.AccountStatus;
import com.agrms.backend.entity.enums.UserRole;
import java.math.BigDecimal;

public record ProfileResponse(
        Long userId,
        String email,
        UserRole role,
        AccountStatus status,
        Long farmerProfileId,
        String fullName,
        String phone,
        String addressLine,
        String district,
        String state,
        String country,
        BigDecimal latitude,
        BigDecimal longitude,
        String primaryLanguage) {}
