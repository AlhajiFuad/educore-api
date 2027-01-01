package com.educore.educore_api.dto;

import java.util.List;

public record StudentAcademicProgressResponse(
        StudentResponse student,
        AttendanceSummaryResponse attendanceSummary,
        List<AttendanceResponse> attendance,
        List<AssessmentScoreResponse> assessmentResults,
        List<ReportCardResponse> publishedReportCards) {
}
