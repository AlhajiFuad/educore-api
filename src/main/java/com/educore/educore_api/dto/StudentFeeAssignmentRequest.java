
package com.educore.educore_api.dto;

import java.math.BigDecimal;

import com.educore.educore_api.enums.DiscountType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StudentFeeAssignmentRequest(
        @NotNull Long enrollmentId,
        @NotNull Long feeStructureId,
        @NotNull DiscountType discountType,
        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal discountValue,
        boolean waived,
        @Size(max = 1000) String waiverReason) {
}
