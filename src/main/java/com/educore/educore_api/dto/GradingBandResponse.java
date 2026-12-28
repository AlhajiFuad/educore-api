
package com.educore.educore_api.dto;

import java.math.BigDecimal;

import com.educore.educore_api.entity.GradingBand;

public record GradingBandResponse(
        Long id,
        Long schoolId,
        String grade,
        BigDecimal minimumPercentage,
        BigDecimal maximumPercentage,
        String remark
) {
    public GradingBandResponse(GradingBand band) {
        this(
            band.getId(),
            band.getSchool().getId(),
            band.getGrade(),
            band.getMinimumPercentage(),
            band.getMaximumPercentage(),
            band.getRemark()
        );
    }
}
