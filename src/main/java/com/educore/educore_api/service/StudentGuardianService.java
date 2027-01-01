package com.educore.educore_api.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.entity.*;
import com.educore.educore_api.enums.*;
import com.educore.educore_api.repository.*;

@Service
public class StudentGuardianService {

    private final StudentGuardianRepository guardianRepository;
    private final StudentProfileRepository studentRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final SchoolRepository schoolRepository;

    public StudentGuardianService(
            StudentGuardianRepository guardianRepository,
            StudentProfileRepository studentRepository,
            SchoolMembershipRepository membershipRepository,
            SchoolRepository schoolRepository) {
        this.guardianRepository = guardianRepository;
        this.studentRepository = studentRepository;
        this.membershipRepository = membershipRepository;
        this.schoolRepository = schoolRepository;
    }

    @Transactional
    public StudentGuardianResponse addGuardian(
            Long schoolId,
            Long studentId,
            Long requesterId,
            boolean platformAdmin,
            CreateStudentGuardianRequest request) {

        School school = getActiveSchool(schoolId);
        authorizeAdmin(schoolId, requesterId, platformAdmin);

        StudentProfile student = studentRepository
                .findByIdAndSchool_IdForUpdate(studentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found in this school."));

        SchoolMembership parent = membershipRepository
                .findByIdAndSchool_Id(request.parentMembershipId(), schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Parent membership not found in this school."));

        if (parent.getRole() != SchoolRole.PARENT) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The selected membership does not have the PARENT role.");
        }

        if (parent.getStatus() != MembershipStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The parent membership must be active before linking it to a student.");
        }

        if (guardianRepository.existsByStudent_IdAndParentMembership_Id(
                studentId, parent.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This parent is already linked to the student.");
        }

        StudentGuardian guardian = new StudentGuardian(
                school,
                student,
                parent,
                request.relationship(),
                request.primaryContact(),
                request.emergencyContact(),
                request.canAccessPortal());

        return new StudentGuardianResponse(
                guardianRepository.save(guardian));
    }

    @Transactional(readOnly = true)
    public Page<StudentGuardianResponse> getGuardiansPage(
            Long schoolId,
            Long studentId,
            Long requesterId,
            boolean platformAdmin,
            int page,
            int size) {

        getActiveSchool(schoolId);
        authorizeAdmin(schoolId, requesterId, platformAdmin);
        findStudent(studentId, schoolId);

        if (page < 0 || size < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be zero or greater and size must be positive.");
        }

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.ASC, "createdAt")
                        .and(Sort.by(Sort.Direction.ASC, "id")));

        return guardianRepository
                .findAllByStudent_IdAndSchool_Id(studentId, schoolId, pageable)
                .map(StudentGuardianResponse::new);
    }

    @Transactional(readOnly = true)
    public List<StudentGuardianResponse> getGuardians(
            Long schoolId,
            Long studentId,
            Long requesterId,
            boolean platformAdmin) {

        getActiveSchool(schoolId);
        authorizeAdmin(schoolId, requesterId, platformAdmin);
        findStudent(studentId, schoolId);

        return guardianRepository
                .findAllByStudent_IdAndSchool_IdOrderByCreatedAtAsc(
                        studentId, schoolId)
                .stream()
                .map(StudentGuardianResponse::new)
                .toList();
    }

    @Transactional
    public StudentGuardianResponse updateGuardian(
            Long schoolId,
            Long studentId,
            Long guardianId,
            Long requesterId,
            boolean platformAdmin,
            UpdateStudentGuardianRequest request) {

        getActiveSchool(schoolId);
        authorizeAdmin(schoolId, requesterId, platformAdmin);

        StudentGuardian guardian = guardianRepository
                .findByIdAndStudent_IdAndSchool_IdForUpdate(
                        guardianId, studentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Guardian relationship not found."));

        guardian.setRelationship(request.relationship());
        guardian.setPrimaryContact(request.primaryContact());
        guardian.setEmergencyContact(request.emergencyContact());
        guardian.setCanAccessPortal(request.canAccessPortal());

        return new StudentGuardianResponse(
                guardianRepository.save(guardian));
    }

    @Transactional
    public void removeGuardian(
            Long schoolId,
            Long studentId,
            Long guardianId,
            Long requesterId,
            boolean platformAdmin) {

        getActiveSchool(schoolId);
        authorizeAdmin(schoolId, requesterId, platformAdmin);

        StudentGuardian guardian = guardianRepository
                .findByIdAndStudent_IdAndSchool_IdForUpdate(
                        guardianId, studentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Guardian relationship not found."));

        guardianRepository.delete(guardian);
    }

    private StudentProfile findStudent(Long studentId, Long schoolId) {
        return studentRepository.findByIdAndSchool_Id(studentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found in this school."));
    }

    private School getActiveSchool(Long schoolId) {
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This school is not active.");
        }

        return school;
    }

    private void authorizeAdmin(
            Long schoolId, Long requesterId, boolean platformAdmin) {

        if (platformAdmin) {
            return;
        }

        SchoolMembership membership = membershipRepository
                .findByUser_IdAndSchool_Id(requesterId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getRole() != SchoolRole.SCHOOL_ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only active school administrators can manage guardian relationships.");
        }
    }
}