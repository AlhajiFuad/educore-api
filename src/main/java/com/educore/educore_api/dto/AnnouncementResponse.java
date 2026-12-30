package com.educore.educore_api.dto;

import java.time.LocalDateTime;

import com.educore.educore_api.entity.SchoolAnnouncement;

public record AnnouncementResponse(
        Long id,
        Long schoolId,
        String title,
        String content,
        boolean published,
        LocalDateTime publishAt,
        LocalDateTime expiresAt,
        Long createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public AnnouncementResponse(SchoolAnnouncement announcement) {
        this(
                announcement.getId(),
                announcement.getSchool().getId(),
                announcement.getTitle(),
                announcement.getContent(),
                announcement.isPublished(),
                announcement.getPublishAt(),
                announcement.getExpiresAt(),
                announcement.getCreatedBy(),
                announcement.getCreatedAt(),
                announcement.getUpdatedAt()
        );
    }
}