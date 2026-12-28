
package com.educore.educore_api.dto;

import com.educore.educore_api.enums.AttendanceStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateAttendanceRequest(
    @NotNull AttendanceStatus status
) {}
