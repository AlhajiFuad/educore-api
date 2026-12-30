
package com.educore.educore_api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.educore.educore_api.entity.StudentFeeAssignment;

public record OverdueFeeResponse(
        Long assignmentId,
        Long studentId,
        String admissionNumber,
        String studentName,
        Long classId,
        String className,
        Long academicYearId,
        String academicYearName,
        String feeName,
        LocalDate dueDate,
        long daysOverdue,
        BigDecimal amountDue,
        BigDecimal totalPaid,
        BigDecimal outstandingBalance,
        String currency
) {
    public OverdueFeeResponse(
            StudentFeeAssignment assignment,
            BigDecimal totalPaid,
            LocalDate asOf) {

        this(
                assignment.getId(),
                assignment.getEnrollment().getStudent().getId(),
                assignment.getEnrollment().getStudent().getAdmissionNumber(),
                assignment.getEnrollment().getStudent().getMembership()
                        .getUser().getFullName(),
                assignment.getEnrollment().getSchoolClass().getId(),
                assignment.getEnrollment().getSchoolClass().getName(),
                assignment.getEnrollment().getAcademicYear().getId(),
                assignment.getEnrollment().getAcademicYear().getName(),
                assignment.getFeeStructure().getName(),
                assignment.getFeeStructure().getDueDate(),
                java.time.temporal.ChronoUnit.DAYS.between(
                        assignment.getFeeStructure().getDueDate(), asOf),
                assignment.getAmountDue(),
                totalPaid,
                assignment.getAmountDue().subtract(totalPaid),
                assignment.getFeeStructure().getCurrency()
        );
    }
}
