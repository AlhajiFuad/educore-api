
package com.educore.educore_api.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

public record UpdateAssessmentScoreRequest(
        @NotNull @DecimalMin("0.00")
        @Digits(integer = 6, fraction = 2)
        BigDecimal score
) {}
