package com.educore.educore_api.dto;

import java.time.LocalDateTime;

import com.educore.educore_api.entity.SchoolMembership;
import com.educore.educore_api.enums.MembershipStatus;
import com.educore.educore_api.enums.SchoolRole;

public record MembershipResponse(
    Long id,
    Long userId,
    String fullName,
    String email,
    Long schoolId,
    SchoolRole role,
    MembershipStatus status,
    LocalDateTime createdAt
) {

    public MembershipResponse(SchoolMembership membership) {
        this(
            membership.getId(),
            membership.getUser().getId(),
            membership.getUser().getFullName(),
            membership.getUser().getEmail(),
            membership.getSchool().getId(),
            membership.getRole(),
            membership.getStatus(),
            membership.getCreatedAt()
        );
    }
}