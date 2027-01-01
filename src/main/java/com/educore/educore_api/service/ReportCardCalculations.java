package com.educore.educore_api.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class ReportCardCalculations {

    private ReportCardCalculations() {
    }

    public static BigDecimal percentage(
            BigDecimal score, BigDecimal maximum) {
        if (maximum == null || maximum.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        return score.multiply(BigDecimal.valueOf(100))
                .divide(maximum, 2, RoundingMode.HALF_UP);
    }
}
