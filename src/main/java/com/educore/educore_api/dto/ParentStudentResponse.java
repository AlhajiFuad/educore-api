package com.educore.educore_api.dto;

import java.util.List;

public record ParentStudentResponse(
        StudentResponse student,
        List<StudentEnrollmentResponse> enrollments
) {
}