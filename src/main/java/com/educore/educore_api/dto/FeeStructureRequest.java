package com.educore.educore_api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.educore.educore_api.enums.FeeCategory;

import jakarta.validation.constraints.*;

public record FeeStructureRequest(

    @NotNull
    Long classId,

    @NotNull
    Long academicYearId,

    @NotBlank
    @Size(max = 150)
    String name,

    @NotNull
    FeeCategory category,

    String description,

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    BigDecimal amount,

    @FutureOrPresent
    LocalDate dueDate

) {}