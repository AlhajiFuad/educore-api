package com.educore.educore_api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.educore.educore_api.entity.FeeStructure;
import com.educore.educore_api.enums.FeeCategory;

public record FeeStructureResponse(
    Long id,
    Long schoolId,
    Long classId,
    String className,
    Long academicYearId,
    String academicYear,
    String name,
    FeeCategory category,
    String description,
    BigDecimal amount,
    String currency,
    LocalDate dueDate,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public FeeStructureResponse(FeeStructure fee) {
        this(
            fee.getId(),
            fee.getSchool().getId(),
            fee.getSchoolClass().getId(),
            fee.getSchoolClass().getName(),
            fee.getAcademicYear().getId(),
            fee.getAcademicYear().getName(),
            fee.getName(),
            fee.getCategory(),
            fee.getDescription(),
            fee.getAmount(),
            fee.getCurrency(),
            fee.getDueDate(),
            fee.getCreatedAt(),
            fee.getUpdatedAt()
        );
    }
}