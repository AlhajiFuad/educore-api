package com.educore.educore_api.dto;

import java.math.BigDecimal;

public record StudentOutstandingResponse(
        Long studentId,
        String admissionNumber,
        BigDecimal totalAmountDue,
        BigDecimal totalPaid,
        BigDecimal outstandingBalance,
        String currency) {
}