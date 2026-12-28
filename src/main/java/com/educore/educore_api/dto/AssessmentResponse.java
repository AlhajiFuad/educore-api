
package com.educore.educore_api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.educore.educore_api.entity.Assessment;
import com.educore.educore_api.enums.AssessmentType;

public record AssessmentResponse(
        Long id,
        Long classSubjectId,
        Long subjectId,
        String subjectName,
        String title,
        String description,
        AssessmentType assessmentType,
        LocalDate assessmentDate,
        BigDecimal maxScore
) {
    public AssessmentResponse(Assessment assessment) {
        this(
            assessment.getId(),
            assessment.getClassSubject().getId(),
            assessment.getClassSubject().getSubject().getId(),
            assessment.getClassSubject().getSubject().getName(),
            assessment.getTitle(),
            assessment.getDescription(),
            assessment.getAssessmentType(),
            assessment.getAssessmentDate(),
            assessment.getMaxScore()
        );
    }
}
