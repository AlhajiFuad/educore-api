package com.educore.educore_api.dto;

import java.math.BigDecimal;

import com.educore.educore_api.entity.StudentReportCardSubject;

public record ReportCardSubjectResponse(
        Long id,
        Long subjectId,
        String subjectName,
        String subjectCode,
        int assessmentCount,
        BigDecimal totalScore,
        BigDecimal totalMaxScore,
        BigDecimal percentage,
        String grade,
        String remark
) {
    public ReportCardSubjectResponse(StudentReportCardSubject subject) {
        this(
            subject.getId(),
            subject.getSubject().getId(),
            subject.getSubjectNameSnapshot(),
            subject.getSubjectCodeSnapshot(),
            subject.getAssessmentCount(),
            subject.getTotalScore(),
            subject.getTotalMaxScore(),
            subject.getPercentage(),
            subject.getGrade(),
            subject.getRemark()
        );
    }
}
