package com.agrms.backend.service;

import com.agrms.backend.dto.common.PagedResponse;
import com.agrms.backend.dto.notification.NotificationPageResponse;
import com.agrms.backend.dto.notification.NotificationResponse;
import com.agrms.backend.entity.NotificationEntity;
import com.agrms.backend.exception.ResourceNotFoundException;
import com.agrms.backend.repository.NotificationRepository;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional(readOnly = true)
    public NotificationPageResponse listMyNotifications(
            Long userId, boolean unreadOnly, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        Page<NotificationEntity> results = unreadOnly
                ? notificationRepository.findByUserIdAndReadOrderByCreatedAtDescIdDesc(userId, false, pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);

        long unreadCount = notificationRepository.countByUserIdAndReadFalse(userId);
        return new NotificationPageResponse(unreadCount, PagedResponse.from(results.map(this::toResponse)));
    }

    @Transactional
    public NotificationResponse markAsRead(Long userId, Long notificationId) {
        NotificationEntity entity = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!entity.isRead()) {
            entity.setRead(true);
            entity.setReadAt(Instant.now());
            entity = notificationRepository.save(entity);
        }
        return toResponse(entity);
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllAsReadByUserId(userId, Instant.now());
    }

    private NotificationResponse toResponse(NotificationEntity n) {
        return new NotificationResponse(
                n.getId(),
                n.getCategory(),
                n.getTitle(),
                n.getMessage(),
                n.isRead(),
                n.isDemo(),
                n.getScheduledFor(),
                n.getReadAt(),
                n.getCreatedAt());
    }
}
