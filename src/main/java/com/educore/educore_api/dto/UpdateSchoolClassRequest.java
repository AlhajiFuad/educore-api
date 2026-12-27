package com.educore.educore_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateSchoolClassRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 50) String level,
        @Size(max = 50) String stream
) {}