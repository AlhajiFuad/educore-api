package com.educore.educore_api.dto;

import java.time.LocalDate;

import com.educore.educore_api.entity.AcademicYear;

public record AcademicYearResponse(
        Long id,
        Long schoolId,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        boolean active
) {
    public AcademicYearResponse(AcademicYear year) {
        this(year.getId(), year.getSchool().getId(), year.getName(),
                year.getStartDate(), year.getEndDate(), year.isActive());
    }
}