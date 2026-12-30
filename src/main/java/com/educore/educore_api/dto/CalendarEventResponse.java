package com.educore.educore_api.dto;

import java.time.LocalDateTime;

import com.educore.educore_api.entity.SchoolCalendarEvent;
import com.educore.educore_api.enums.CalendarEventType;

public record CalendarEventResponse(
        Long id,
        Long schoolId,
        String title,
        String description,
        CalendarEventType eventType,
        LocalDateTime startAt,
        LocalDateTime endAt,
        boolean allDay,
        String location,
        boolean published,
        Long createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public CalendarEventResponse(SchoolCalendarEvent event) {
        this(
                event.getId(),
                event.getSchool().getId(),
                event.getTitle(),
                event.getDescription(),
                event.getEventType(),
                event.getStartAt(),
                event.getEndAt(),
                event.isAllDay(),
                event.getLocation(),
                event.isPublished(),
                event.getCreatedBy(),
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }
}