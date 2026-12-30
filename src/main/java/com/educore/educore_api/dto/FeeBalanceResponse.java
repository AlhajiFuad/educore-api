package com.educore.educore_api.dto;

import java.math.BigDecimal;

import com.educore.educore_api.entity.StudentFeeAssignment;

public record FeeBalanceResponse(
        Long assignmentId,
        Long studentId,
        String admissionNumber,
        String feeName,
        BigDecimal feeAmount,
        BigDecimal amountDue,
        BigDecimal totalPaid,
        BigDecimal outstandingBalance,
        String currency,
        boolean waived
) {
    public FeeBalanceResponse(
            StudentFeeAssignment assignment,
            BigDecimal totalPaid) {

        this(
                assignment.getId(),
                assignment.getEnrollment().getStudent().getId(),
                assignment.getEnrollment().getStudent().getAdmissionNumber(),
                assignment.getFeeStructure().getName(),
                assignment.getFeeAmount(),
                assignment.getAmountDue(),
                totalPaid,
                assignment.getAmountDue().subtract(totalPaid),
                assignment.getFeeStructure().getCurrency(),
                assignment.isWaived()
        );
    }
}