package com.agrms.backend.dto.admin;

import com.agrms.backend.entity.enums.DiseasePestEntryType;

public record AdminDiseasePestResponse(
        Long id,
        DiseasePestEntryType entryType,
        String name,
        String affectedCrops,
        String symptoms,
        String preventiveMeasures,
        String correctiveMeasures,
        String severityLevel,
        boolean active) {}
