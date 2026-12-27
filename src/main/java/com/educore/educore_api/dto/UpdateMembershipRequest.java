package com.educore.educore_api.dto;

import com.educore.educore_api.enums.MembershipStatus;
import com.educore.educore_api.enums.SchoolRole;

import jakarta.validation.constraints.NotNull;

public record UpdateMembershipRequest(

    @NotNull(message = "A school role is required")
    SchoolRole role,

    @NotNull(message = "A membership status is required")
    MembershipStatus status

) {}