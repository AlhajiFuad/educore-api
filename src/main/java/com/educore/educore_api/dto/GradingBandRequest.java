
package com.educore.educore_api.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

public record GradingBandRequest(
        @NotBlank @Size(max = 10) String grade,

        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("100.00")
        @Digits(integer = 3, fraction = 2)
        BigDecimal minimumPercentage,

        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("100.00")
        @Digits(integer = 3, fraction = 2)
        BigDecimal maximumPercentage,

        @NotBlank @Size(max = 150) String remark
) {}
