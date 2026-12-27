package com.educore.educore_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectSchoolApplicationRequest(

    @NotBlank(message = "A rejection reason is required")
    @Size(max = 2000)
    String reason

) {}