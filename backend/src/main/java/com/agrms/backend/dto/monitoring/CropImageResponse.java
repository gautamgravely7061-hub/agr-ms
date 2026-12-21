package com.agrms.backend.dto.monitoring;

import java.time.Instant;

public record CropImageResponse(
        Long id,
        Long monitoringLogId,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        String caption,
        Instant uploadedAt,
        String viewUrl) {}
