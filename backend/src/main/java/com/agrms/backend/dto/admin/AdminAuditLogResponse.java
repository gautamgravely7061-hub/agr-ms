package com.agrms.backend.dto.admin;

import java.time.Instant;

public record AdminAuditLogResponse(
        Long id,
        Long actorUserId,
        String actorEmail,
        String action,
        String entityType,
        String entityId,
        String detailsJson,
        Instant createdAt) {}
