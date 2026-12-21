package com.agrms.backend.dto.crop;

public record MasterCropOptionResponse(
        Long id,
        String cropName,
        String category,
        String typicalSeason,
        Integer typicalDurationDays) {}
