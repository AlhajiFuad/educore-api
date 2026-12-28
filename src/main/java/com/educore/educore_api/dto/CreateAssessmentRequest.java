
package com.educore.educore_api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.educore.educore_api.enums.AssessmentType;

import jakarta.validation.constraints.*;

public record CreateAssessmentRequest(
        @NotNull Long classSubjectId,
        @NotBlank @Size(max = 150) String title,
        String description,
        @NotNull AssessmentType assessmentType,
        @NotNull LocalDate assessmentDate,
        @NotNull @DecimalMin("0.01") @Digits(integer = 6, fraction = 2)
        BigDecimal maxScore
) {}
