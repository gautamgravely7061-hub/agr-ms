package com.agrms.backend.dto.recommendation;

import com.agrms.backend.entity.enums.RecommendationType;
import java.time.Instant;

public record RecommendationResponse(
        Long id,
        RecommendationType recType,
        Long plotId,
        String plotName,
        Long cropId,
        String cropName,
        String summaryText,
        String modelVersion,
        boolean fallback,
        boolean mlServiceUnavailable,
        String inputSnapshotJson,
        String outputJson,
        String warningsText,
        Instant createdAt) {}
