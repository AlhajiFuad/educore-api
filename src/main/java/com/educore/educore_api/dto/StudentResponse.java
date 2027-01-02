package com.educore.educore_api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.educore.educore_api.entity.SchoolMembership;
import com.educore.educore_api.entity.StudentProfile;

public record StudentResponse(
        Long id,
        Long membershipId,
        Long userId,
        String fullName,
        String email,
        String admissionNumber,
        LocalDate dateOfBirth,
        String gender,
        String guardianName,
        String guardianPhone,
        String guardianEmail,
        String address,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public StudentResponse(StudentProfile student) {
        this(
                student.getId(),
                student.getMembership() == null ? null : student.getMembership().getId(),
                student.getMembership() == null ? null : student.getMembership().getUser().getId(),
                student.getFullName(),
                student.getMembership() == null ? null : student.getMembership().getUser().getEmail(),
                student.getAdmissionNumber(),
                student.getDateOfBirth(),
                student.getGender(),
                student.getGuardianName(),
                student.getGuardianPhone(),
                student.getGuardianEmail(),
                student.getAddress(),
                student.getCreatedAt(),
                student.getUpdatedAt());
    }
}
