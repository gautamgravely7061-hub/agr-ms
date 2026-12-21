package com.agrms.backend.dto.admin;

import com.agrms.backend.entity.enums.RecommendationType;
import java.time.Instant;

public record AdminRecommendationAuditResponse(
        Long id,
        Long farmerId,
        String farmerName,
        String farmerEmail,
        RecommendationType recType,
        String plotName,
        String cropName,
        String summaryText,
        String modelVersion,
        boolean fallback,
        String inputSnapshotJson,
        String outputJson,
        String warningsText,
        Instant createdAt) {}
