
package com.educore.educore_api.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record BulkAttendanceRequest(
    @NotNull LocalDate attendanceDate,
    @NotEmpty List<@Valid AttendanceItemRequest> records
) {}
