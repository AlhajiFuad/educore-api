package com.educore.educore_api.dto;

import java.time.LocalDateTime;

import com.educore.educore_api.entity.SchoolMembership;
import com.educore.educore_api.enums.MembershipStatus;
import com.educore.educore_api.enums.SchoolRole;

public record InvitationResponse(
        Long membershipId,
        Long schoolId,
        String schoolName,
        SchoolRole role,
        MembershipStatus status,
        LocalDateTime createdAt
) {
    public InvitationResponse(SchoolMembership membership) {
        this(
                membership.getId(),
                membership.getSchool().getId(),
                membership.getSchool().getName(),
                membership.getRole(),
                membership.getStatus(),
                membership.getCreatedAt()
        );
    }
}