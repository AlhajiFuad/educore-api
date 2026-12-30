package com.educore.educore_api.dto;

import com.educore.educore_api.enums.GuardianRelationship;

import jakarta.validation.constraints.NotNull;

public record UpdateStudentGuardianRequest(
        @NotNull GuardianRelationship relationship,
        boolean primaryContact,
        boolean emergencyContact,
        boolean canAccessPortal
) {
}