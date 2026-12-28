package com.educore.educore_api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.educore.educore_api.entity.StudentEnrollment;
import com.educore.educore_api.enums.EnrollmentStatus;

public record StudentEnrollmentResponse(
        Long id,
        Long studentId,
        Long academicYearId,
        String academicYearName,
        Long classId,
        String className,
        String level,
        String stream,
        EnrollmentStatus status,
        LocalDate enrolledAt,
        LocalDate leftAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public StudentEnrollmentResponse(StudentEnrollment enrollment) {
        this(
                enrollment.getId(),
                enrollment.getStudent().getId(),
                enrollment.getAcademicYear().getId(),
                enrollment.getAcademicYear().getName(),
                enrollment.getSchoolClass().getId(),
                enrollment.getSchoolClass().getName(),
                enrollment.getSchoolClass().getLevel(),
                enrollment.getSchoolClass().getStream(),
                enrollment.getStatus(),
                enrollment.getEnrolledAt(),
                enrollment.getLeftAt(),
                enrollment.getCreatedAt(),
                enrollment.getUpdatedAt());
    }
}
