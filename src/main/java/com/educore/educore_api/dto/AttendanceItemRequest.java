
package com.educore.educore_api.dto;

import com.educore.educore_api.enums.AttendanceStatus;

import jakarta.validation.constraints.NotNull;

public record AttendanceItemRequest(
        @NotNull Long enrollmentId,
        @NotNull AttendanceStatus status) {
}
