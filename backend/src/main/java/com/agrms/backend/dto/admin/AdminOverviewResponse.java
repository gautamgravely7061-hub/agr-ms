package com.agrms.backend.dto.admin;

public record AdminOverviewResponse(
        long totalFarmers,
        long activeFarmers,
        long suspendedFarmers,
        long pendingFarmers,
        long totalCrops,
        long totalMasterCrops,
        long totalSoilBenchmarks,
        long totalDiseasePestEntries,
        long totalRecommendations,
        long fallbackRecommendations) {}
