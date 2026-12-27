package com.educore.educore_api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.educore.educore_api.entity.TeacherProfile;

public record TeacherResponse(
        Long id,
        Long membershipId,
        Long userId,
        String fullName,
        String email,
        String employeeNumber,
        String qualification,
        String specialization,
        LocalDate employmentDate,
        LocalDateTime createdAt
) {

    public TeacherResponse(TeacherProfile profile) {
        this(
                profile.getId(),
                profile.getMembership().getId(),
                profile.getMembership().getUser().getId(),
                profile.getMembership().getUser().getFullName(),
                profile.getMembership().getUser().getEmail(),
                profile.getEmployeeNumber(),
                profile.getQualification(),
                profile.getSpecialization(),
                profile.getEmploymentDate(),
                profile.getCreatedAt()
        );
    }
}