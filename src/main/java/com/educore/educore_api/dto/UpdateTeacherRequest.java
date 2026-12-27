package com.educore.educore_api.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Size;

public record UpdateTeacherRequest(

        @Size(max = 50)
        String employeeNumber,

        @Size(max = 150)
        String qualification,

        @Size(max = 150)
        String specialization,

        LocalDate employmentDate

) {}