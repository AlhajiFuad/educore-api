package com.educore.educore_api.dto;

import java.time.LocalDateTime;

import com.educore.educore_api.entity.SchoolNotification;
import com.educore.educore_api.enums.NotificationType;

public record NotificationResponse(
        Long id,
        Long schoolId,
        Long studentId,
        NotificationType type,
        String title,
        String message,
        boolean read,
        LocalDateTime readAt,
        LocalDateTime createdAt) {

    public NotificationResponse(SchoolNotification notification) {
        this(
            notification.getId(),
            notification.getSchool().getId(),
            notification.getStudent() == null
                ? null : notification.getStudent().getId(),
            notification.getType(),
            notification.getTitle(),
            notification.getMessage(),
            notification.isRead(),
            notification.getReadAt(),
            notification.getCreatedAt()
        );
    }
}
