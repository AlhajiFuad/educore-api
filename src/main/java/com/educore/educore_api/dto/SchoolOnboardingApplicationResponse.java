package com.educore.educore_api.dto;

import java.time.Instant;

import com.educore.educore_api.entity.SchoolOnboardingApplication;

public record SchoolOnboardingApplicationResponse(
    Long id,
    SchoolResponse school,
    String adminFullName,
    String adminEmail,
    Instant submittedAt,
    Instant reviewedAt,
    String rejectionReason
) {
    public SchoolOnboardingApplicationResponse(
            SchoolOnboardingApplication application) {

        this(
            application.getId(),
            new SchoolResponse(application.getSchool()),
            application.getAdminFullName(),
            application.getAdminEmail(),
            application.getSubmittedAt(),
            application.getReviewedAt(),
            application.getRejectionReason()
        );
    }
}