package com.educore.educore_api.dto;

import jakarta.validation.constraints.Size;

public record ApproveSchoolApplicationRequest(

    @Size(min = 12, max = 72,
          message = "Initial password must be between 12 and 72 characters")
    String initialPassword

) {}