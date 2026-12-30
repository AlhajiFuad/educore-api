package com.educore.educore_api.dto;

import java.math.BigDecimal;

public record ClassFeeSummaryResponse(
        Long classId,
        String className,
        Long academicYearId,
        String academicYearName,
        long assignmentCount,
        BigDecimal totalAmountDue,
        BigDecimal collectedInPeriod,
        BigDecimal currentOutstandingBalance,
        long waivedAssignmentCount,
        String currency) {
}