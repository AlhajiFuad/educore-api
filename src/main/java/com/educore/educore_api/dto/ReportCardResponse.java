package com.educore.educore_api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.educore.educore_api.entity.StudentReportCard;
import com.educore.educore_api.entity.StudentReportCardSubject;

public record ReportCardResponse(
        Long id,
        Long schoolId,
        Long studentId,
        String studentName,
        String admissionNumber,
        Long enrollmentId,
        Long academicYearId,
        Long termId,
        String termName,
        LocalDate termStartDate,
        LocalDate termEndDate,
        String className,
        String status,
        BigDecimal totalScore,
        BigDecimal totalMaxScore,
        BigDecimal overallPercentage,
        String overallGrade,
        String overallRemark,
        String teacherRemark,
        String headteacherRemark,
        LocalDateTime generatedAt,
        LocalDateTime publishedAt,
        List<ReportCardSubjectResponse> subjects
) {
    public ReportCardResponse(
            StudentReportCard reportCard,
            List<StudentReportCardSubject> subjects) {
        this(
            reportCard.getId(),
            reportCard.getSchool().getId(),
            reportCard.getStudentEnrollment().getStudent().getId(),
            reportCard.getStudentEnrollment().getStudent()
                .getMembership().getUser().getFullName(),
            reportCard.getStudentEnrollment().getStudent().getAdmissionNumber(),
            reportCard.getStudentEnrollment().getId(),
            reportCard.getAcademicTerm().getAcademicYear().getId(),
            reportCard.getAcademicTerm().getId(),
            reportCard.getAcademicTerm().getName(),
            reportCard.getAcademicTerm().getStartDate(),
            reportCard.getAcademicTerm().getEndDate(),
            reportCard.getStudentEnrollment().getSchoolClass().getName(),
            reportCard.getStatus().name(),
            reportCard.getTotalScore(),
            reportCard.getTotalMaxScore(),
            reportCard.getOverallPercentage(),
            reportCard.getOverallGrade(),
            reportCard.getOverallRemark(),
            reportCard.getTeacherRemark(),
            reportCard.getHeadteacherRemark(),
            reportCard.getGeneratedAt(),
            reportCard.getPublishedAt(),
            subjects.stream().map(ReportCardSubjectResponse::new).toList()
        );
    }
}
