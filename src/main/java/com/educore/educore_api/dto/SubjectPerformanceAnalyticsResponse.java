package com.educore.educore_api.dto;

import java.math.BigDecimal;

public record SubjectPerformanceAnalyticsResponse(
        Long classId,
        String className,
        Long subjectId,
        String subjectName,
        long assessmentResults,
        BigDecimal totalScore,
        BigDecimal totalMaxScore,
        BigDecimal averagePercentage) {
}
