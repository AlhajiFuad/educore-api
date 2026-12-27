package com.educore.educore_api.dto;

import jakarta.validation.constraints.NotNull;

public record AssignClassTeacherRequest(
        @NotNull Long teacherId
) {}