package com.agrms.backend.dto.notification;

import com.agrms.backend.entity.enums.NotificationCategory;
import java.time.Instant;

public record NotificationResponse(
        Long id,
        NotificationCategory category,
        String title,
        String message,
        boolean read,
        boolean demo,
        Instant scheduledFor,
        Instant readAt,
        Instant createdAt) {}
