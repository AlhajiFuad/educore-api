package com.educore.educore_api.dto;

import java.time.LocalDateTime;
import com.educore.educore_api.entity.Subject;

public record SubjectResponse(
    Long id,
    Long schoolId,
    String code,
    String name,
    String description,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public SubjectResponse(Subject subject) {
        this(
            subject.getId(),
            subject.getSchool().getId(),
            subject.getCode(),
            subject.getName(),
            subject.getDescription(),
            subject.getCreatedAt(),
            subject.getUpdatedAt()
        );
    }
}