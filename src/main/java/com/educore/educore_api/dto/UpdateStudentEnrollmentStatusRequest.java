package com.educore.educore_api.dto;

import com.educore.educore_api.enums.EnrollmentStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateStudentEnrollmentStatusRequest(
        @NotNull EnrollmentStatus status) {
}
