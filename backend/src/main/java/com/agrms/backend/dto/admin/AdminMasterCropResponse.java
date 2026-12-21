package com.agrms.backend.dto.admin;

import java.math.BigDecimal;

public record AdminMasterCropResponse(
        Long id,
        String cropName,
        String scientificName,
        String category,
        String typicalSeason,
        BigDecimal idealPhMin,
        BigDecimal idealPhMax,
        BigDecimal idealTempMinC,
        BigDecimal idealTempMaxC,
        String waterRequirement,
        Integer typicalDurationDays,
        String cultivationGuidelines,
        boolean active) {}
