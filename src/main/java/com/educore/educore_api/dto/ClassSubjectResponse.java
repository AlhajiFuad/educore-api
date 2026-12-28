package com.educore.educore_api.dto;

import java.time.LocalDateTime;
import com.educore.educore_api.entity.ClassSubject;

public record ClassSubjectResponse(
    Long id,
    Long classId,
    String className,
    Long academicYearId,
    String academicYearName,
    Long subjectId,
    String subjectCode,
    String subjectName,
    LocalDateTime assignedAt
) {
    public ClassSubjectResponse(ClassSubject assignment) {
        this(
            assignment.getId(),
            assignment.getSchoolClass().getId(),
            assignment.getSchoolClass().getName(),
            assignment.getSchoolClass().getAcademicYear().getId(),
            assignment.getSchoolClass().getAcademicYear().getName(),
            assignment.getSubject().getId(),
            assignment.getSubject().getCode(),
            assignment.getSubject().getName(),
            assignment.getAssignedAt()
        );
    }
}