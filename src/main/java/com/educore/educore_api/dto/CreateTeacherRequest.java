package com.educore.educore_api.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTeacherRequest(

        @NotNull(message = "A teacher membership ID is required")
        Long membershipId,

        @Size(max = 50)
        String employeeNumber,

        @Size(max = 150)
        String qualification,

        @Size(max = 150)
        String specialization,

        LocalDate employmentDate

) {}
