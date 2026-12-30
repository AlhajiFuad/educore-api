package com.educore.educore_api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.educore.educore_api.enums.PaymentMethod;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RecordFeePaymentRequest(

        @NotNull
        @DecimalMin(value = "0.01")
        @Digits(integer = 10, fraction = 2)
        BigDecimal amount,

        @NotNull
        PaymentMethod paymentMethod,

        @Size(max = 150)
        String referenceNumber,

        @Size(max = 2000)
        String notes,

        LocalDate paymentDate
) {}