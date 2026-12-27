package com.educore.educore_api.dto;

import com.educore.educore_api.enums.SchoolRole;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateMembershipRequest(

    @NotBlank(message = "User email is required")
    @Email(message = "A valid email address is required")
    String email,

    @NotNull(message = "A school role is required")
    SchoolRole role

) {}