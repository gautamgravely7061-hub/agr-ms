package com.agrms.backend.controller;

import com.agrms.backend.dto.notification.NotificationPageResponse;
import com.agrms.backend.dto.notification.NotificationResponse;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.FarmingReminderScheduler;
import com.agrms.backend.service.NotificationService;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@PreAuthorize("hasAnyRole('FARMER', 'ADMIN')")
public class NotificationController {

    private final NotificationService notificationService;
    private final FarmingReminderScheduler reminderScheduler;

    public NotificationController(
            NotificationService notificationService,
            FarmingReminderScheduler reminderScheduler) {
        this.notificationService = notificationService;
        this.reminderScheduler = reminderScheduler;
    }

    @GetMapping
    public ResponseEntity<NotificationPageResponse> listNotifications(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return ResponseEntity.ok(
                notificationService.listMyNotifications(principal.getUserId(), unreadOnly, page, size));
    }

    @PostMapping("/check-reminders")
    @PreAuthorize("hasRole('FARMER')")
    public ResponseEntity<Map<String, Integer>> checkDueReminders() {
        int created = reminderScheduler.generateDueReminders(LocalDate.now(ZoneOffset.UTC));
        return ResponseEntity.ok(Map.of("createdReminders", created));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(notificationService.markAsRead(principal.getUserId(), id));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Integer>> markAllAsRead(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        int updated = notificationService.markAllAsRead(principal.getUserId());
        return ResponseEntity.ok(Map.of("markedReadCount", updated));
    }
}
