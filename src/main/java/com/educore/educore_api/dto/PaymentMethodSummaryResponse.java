package com.educore.educore_api.dto;

import java.math.BigDecimal;

import com.educore.educore_api.enums.PaymentMethod;

public record PaymentMethodSummaryResponse(
        PaymentMethod paymentMethod,
        long transactionCount,
        BigDecimal totalCollected,
        String currency) {
}