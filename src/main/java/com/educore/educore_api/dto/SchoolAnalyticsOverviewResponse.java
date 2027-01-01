package com.educore.educore_api.dto;

import java.util.List;
import java.util.Map;

public record SchoolAnalyticsOverviewResponse(
        long totalStudents,
        long activeEnrollments,
        long inactiveEnrollments,
        Map<String, Long> enrollmentsByStatus,
        List<ClassEnrollmentAnalyticsResponse> classes) {
}
