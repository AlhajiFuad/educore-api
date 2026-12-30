package com.educore.educore_api.dto;

import java.math.BigDecimal;

public record FinancialReportSummaryResponse(
        long assignmentCount,
        long waivedAssignmentCount,
        BigDecimal totalOriginalFees,
        BigDecimal totalDiscounts,
        BigDecimal totalAmountDue,
        BigDecimal collectedInPeriod,
        BigDecimal currentOutstandingBalance,
        String currency) {
}