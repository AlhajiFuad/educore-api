package com.educore.educore_api.dto;

import java.time.LocalDate;

import com.educore.educore_api.entity.AcademicTerm;

public record AcademicTermResponse(
        Long id,
        Long academicYearId,
        String name,
        LocalDate startDate,
        LocalDate endDate
) {
    public AcademicTermResponse(AcademicTerm term) {
        this(term.getId(), term.getAcademicYear().getId(),
                term.getName(), term.getStartDate(), term.getEndDate());
    }
}