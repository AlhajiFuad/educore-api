package com.educore.educore_api.controller;

import java.util.List;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.NotificationResponse;
import com.educore.educore_api.service.NotificationService;

@RestController
@RequestMapping("/api/schools/{schoolId}/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getMine(
            @PathVariable Long schoolId,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(notificationService.getMyNotifications(
            schoolId, userId(jwt), unreadOnly));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Long> unreadCount(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(
            notificationService.getUnreadCount(schoolId, userId(jwt)));
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponse> markRead(
            @PathVariable Long schoolId,
            @PathVariable Long notificationId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(notificationService.markRead(
            schoolId, notificationId, userId(jwt)));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Integer> markAllRead(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(
            notificationService.markAllRead(schoolId, userId(jwt)));
    }


    @PostMapping("/fee-reminders")
    public ResponseEntity<Integer> sendFeeReminders(
            @PathVariable Long schoolId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(notificationService.sendOverdueFeeReminders(
            schoolId,
            userId(jwt),
            "PLATFORM_ADMIN".equals(jwt.getClaimAsString("platformRole")),
            asOf));
    }

    private Long userId(Jwt jwt) {
        Object id = jwt.getClaim("userId");
        if (!(id instanceof Number)) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.UNAUTHORIZED,
                "Authenticated user ID is missing.");
        }
        return ((Number) id).longValue();
    }
}
