package com.educore.educore_api.dto;

import jakarta.validation.constraints.NotNull;

public record CreateStudentEnrollmentRequest(
        @NotNull Long academicYearId,
        @NotNull Long classId) {
}
