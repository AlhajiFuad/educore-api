
package com.educore.educore_api.dto;

import java.math.BigDecimal;

import com.educore.educore_api.entity.AssessmentScore;

public record AssessmentScoreResponse(
        Long id,
        Long assessmentId,
        Long enrollmentId,
        Long studentId,
        String admissionNumber,
        String studentName,
        BigDecimal score,
        BigDecimal maxScore,
        BigDecimal percentage,
        String grade,
        String remark
) {
    public AssessmentScoreResponse(
            AssessmentScore result, String grade, String remark) {
        this(
            result.getId(),
            result.getAssessment().getId(),
            result.getStudentEnrollment().getId(),
            result.getStudentEnrollment().getStudent().getId(),
            result.getStudentEnrollment().getStudent().getAdmissionNumber(),
            result.getStudentEnrollment().getStudent()
                .getMembership().getUser().getFullName(),
            result.getScore(),
            result.getAssessment().getMaxScore(),
            result.getScore()
                .multiply(BigDecimal.valueOf(100))
                .divide(
                    result.getAssessment().getMaxScore(),
                    2,
                    java.math.RoundingMode.HALF_UP),
            grade,
            remark
        );
    }
}
