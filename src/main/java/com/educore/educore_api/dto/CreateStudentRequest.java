package com.educore.educore_api.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateStudentRequest(
        @NotNull Long membershipId,
        @NotBlank @Size(max = 50) String admissionNumber,
        LocalDate dateOfBirth,
        @Size(max = 20) String gender,
        @Size(max = 150) String guardianName,
        @Size(max = 30) String guardianPhone,
        @Size(max = 150) String guardianEmail,
        String address) {
}
