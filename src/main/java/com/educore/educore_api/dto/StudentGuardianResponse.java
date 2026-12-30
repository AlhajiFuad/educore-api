package com.educore.educore_api.dto;

import java.time.LocalDateTime;

import com.educore.educore_api.entity.StudentGuardian;
import com.educore.educore_api.enums.GuardianRelationship;
import com.educore.educore_api.enums.SchoolRole;
import com.educore.educore_api.enums.MembershipStatus;

public record StudentGuardianResponse(
        Long id,
        Long studentId,
        Long parentMembershipId,
        Long parentUserId,
        String parentName,
        String parentEmail,
        SchoolRole parentRole,
        MembershipStatus membershipStatus,
        GuardianRelationship relationship,
        boolean primaryContact,
        boolean emergencyContact,
        boolean canAccessPortal,
        LocalDateTime createdAt
) {
    public StudentGuardianResponse(StudentGuardian guardian) {
        this(
            guardian.getId(),
            guardian.getStudent().getId(),
            guardian.getParentMembership().getId(),
            guardian.getParentMembership().getUser().getId(),
            guardian.getParentMembership().getUser().getFullName(),
            guardian.getParentMembership().getUser().getEmail(),
            guardian.getParentMembership().getRole(),
            guardian.getParentMembership().getStatus(),
            guardian.getRelationship(),
            guardian.isPrimaryContact(),
            guardian.isEmergencyContact(),
            guardian.isCanAccessPortal(),
            guardian.getCreatedAt()
        );
    }
}