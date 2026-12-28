
package com.educore.educore_api.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTimetableEntryRequest(
    @NotNull Long classSubjectId,
    Long teacherId,
    @NotNull DayOfWeek dayOfWeek,
    @NotNull LocalTime startTime,
    @NotNull LocalTime endTime,
    @Size(max = 100) String room
) {}
