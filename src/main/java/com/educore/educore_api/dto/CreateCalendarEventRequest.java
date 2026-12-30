package com.educore.educore_api.dto;

import java.time.LocalDateTime;

import com.educore.educore_api.enums.CalendarEventType;

import jakarta.validation.constraints.*;

public record CreateCalendarEventRequest(
        @NotBlank @Size(max = 150) String title,
        @Size(max = 5000) String description,
        @NotNull CalendarEventType eventType,
        @NotNull LocalDateTime startAt,
        @NotNull LocalDateTime endAt,
        boolean allDay,
        @Size(max = 255) String location
) {}