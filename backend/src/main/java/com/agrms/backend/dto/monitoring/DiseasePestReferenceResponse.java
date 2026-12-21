package com.agrms.backend.dto.monitoring;

import com.agrms.backend.entity.enums.DiseasePestEntryType;

public record DiseasePestReferenceResponse(
        Long id,
        DiseasePestEntryType entryType,
        String name,
        String affectedCrops,
        String symptoms,
        String preventiveMeasures,
        String correctiveMeasures,
        String severityLevel) {}
