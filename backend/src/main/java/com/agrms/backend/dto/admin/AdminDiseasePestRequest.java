package com.agrms.backend.dto.admin;

import com.agrms.backend.entity.enums.DiseasePestEntryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminDiseasePestRequest(
        @NotNull(message = "Entry type is required")
        DiseasePestEntryType entryType,

        @NotBlank(message = "Name is required")
        @Size(max = 150)
        String name,

        @Size(max = 255) String affectedCrops,
        String symptoms,
        String preventiveMeasures,
        String correctiveMeasures,
        @Size(max = 20) String severityLevel,
        Boolean active) {}
