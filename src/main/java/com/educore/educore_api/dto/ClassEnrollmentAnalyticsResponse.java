package com.educore.educore_api.dto;

public record ClassEnrollmentAnalyticsResponse(
        Long classId,
        String className,
        long totalEnrollments,
        long activeEnrollments) {
}
