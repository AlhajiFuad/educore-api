
package com.educore.educore_api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.educore.educore_api.entity.StudentFeeAssignment;
import com.educore.educore_api.enums.DiscountType;
import com.educore.educore_api.enums.FeeCategory;

public record StudentFeeAssignmentResponse(
        Long id,
        Long enrollmentId,
        Long studentId,
        String admissionNumber,
        Long classId,
        String className,
        Long academicYearId,
        String academicYear,
        Long feeStructureId,
        String feeName,
        FeeCategory category,
        BigDecimal feeAmount,
        DiscountType discountType,
        BigDecimal discountValue,
        BigDecimal discountAmount,
        BigDecimal amountDue,
        String currency,
        boolean waived,
        String waiverReason,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public StudentFeeAssignmentResponse(StudentFeeAssignment assignment) {
        this(
                assignment.getId(),
                assignment.getEnrollment().getId(),
                assignment.getEnrollment().getStudent().getId(),
                assignment.getEnrollment().getStudent().getAdmissionNumber(),
                assignment.getEnrollment().getSchoolClass().getId(),
                assignment.getEnrollment().getSchoolClass().getName(),
                assignment.getEnrollment().getAcademicYear().getId(),
                assignment.getEnrollment().getAcademicYear().getName(),
                assignment.getFeeStructure().getId(),
                assignment.getFeeStructure().getName(),
                assignment.getFeeStructure().getCategory(),
                assignment.getFeeAmount(),
                assignment.getDiscountType(),
                assignment.getDiscountValue(),
                assignment.getDiscountAmount(),
                assignment.getAmountDue(),
                assignment.getFeeStructure().getCurrency(),
                assignment.isWaived(),
                assignment.getWaiverReason(),
                assignment.getCreatedAt(),
                assignment.getUpdatedAt()
        );
    }
}
