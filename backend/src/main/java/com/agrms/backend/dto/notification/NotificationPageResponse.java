package com.agrms.backend.dto.notification;

import com.agrms.backend.dto.common.PagedResponse;

public record NotificationPageResponse(
        long unreadCount,
        PagedResponse<NotificationResponse> page) {}
