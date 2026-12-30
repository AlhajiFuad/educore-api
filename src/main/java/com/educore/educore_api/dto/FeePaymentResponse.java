package com.educore.educore_api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.educore.educore_api.entity.FeePayment;
import com.educore.educore_api.enums.PaymentMethod;
import com.educore.educore_api.enums.PaymentStatus;

public record FeePaymentResponse(
        Long id,
        Long schoolId,
        Long assignmentId,
        Long studentId,
        String admissionNumber,
        String feeName,
        String receiptNumber,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod,
        String referenceNumber,
        String notes,
        LocalDate paymentDate,
        PaymentStatus status,
        Long recordedByUserId,
        Long voidedByUserId,
        String voidReason,
        LocalDateTime voidedAt,
        LocalDateTime createdAt
) {
    public FeePaymentResponse(FeePayment payment) {
        this(
                payment.getId(),
                payment.getSchoolId(),
                payment.getFeeAssignment().getId(),
                payment.getFeeAssignment().getEnrollment().getStudent().getId(),
                payment.getFeeAssignment().getEnrollment().getStudent()
                        .getAdmissionNumber(),
                payment.getFeeAssignment().getFeeStructure().getName(),
                payment.getReceiptNumber(),
                payment.getAmount(),
                payment.getFeeAssignment().getFeeStructure().getCurrency(),
                payment.getPaymentMethod(),
                payment.getReferenceNumber(),
                payment.getNotes(),
                payment.getPaymentDate(),
                payment.getStatus(),
                payment.getRecordedByUserId(),
                payment.getVoidedByUserId(),
                payment.getVoidReason(),
                payment.getVoidedAt(),
                payment.getCreatedAt()
        );
    }
}