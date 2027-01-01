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

import com.educore.educore_api.dto.CreateTeacherRequest;
import com.educore.educore_api.dto.TeacherResponse;
import com.educore.educore_api.dto.UpdateTeacherRequest;
import com.educore.educore_api.entity.School;
import com.educore.educore_api.entity.SchoolMembership;
import com.educore.educore_api.entity.TeacherProfile;
import com.educore.educore_api.enums.MembershipStatus;
import com.educore.educore_api.enums.SchoolOnboardingStatus;
import com.educore.educore_api.enums.SchoolRole;
import com.educore.educore_api.repository.SchoolMembershipRepository;
import com.educore.educore_api.repository.SchoolRepository;
import com.educore.educore_api.repository.TeacherProfileRepository;

@Service
public class TeacherService {

    private final TeacherProfileRepository teacherRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final SchoolRepository schoolRepository;

    public TeacherService(
            TeacherProfileRepository teacherRepository,
            SchoolMembershipRepository membershipRepository,
            SchoolRepository schoolRepository) {

        this.teacherRepository = teacherRepository;
        this.membershipRepository = membershipRepository;
        this.schoolRepository = schoolRepository;
    }

    @Transactional
    public TeacherResponse createTeacher(
            Long schoolId,
            Long requesterId,
            boolean platformAdmin,
            CreateTeacherRequest request) {

        School school = getActiveSchoolForUpdate(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        SchoolMembership membership = membershipRepository
                .findByIdAndSchoolIdForUpdate(request.membershipId(), schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Teacher membership not found in this school."));

        if (membership.getRole() != SchoolRole.TEACHER
                || membership.getStatus() != MembershipStatus.ACTIVE) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only active teacher memberships can have teacher profiles.");
        }

        if (teacherRepository.existsByMembership_Id(membership.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A teacher profile already exists for this membership.");
        }

        TeacherProfile profile = new TeacherProfile(
                membership,
                request.employeeNumber(),
                request.qualification(),
                request.specialization(),
                request.employmentDate());

        return new TeacherResponse(teacherRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<TeacherResponse> getTeachers(
            Long schoolId,
            Long requesterId,
            boolean platformAdmin) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        return teacherRepository.findAllByMembership_School_Id(schoolId)
                .stream()
                .map(TeacherResponse::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<TeacherResponse> getTeachersPage(
            Long schoolId, Long requesterId, boolean platformAdmin, Pageable pageable) {
        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        Pageable safePageable = PageRequest.of(
                pageable.getPageNumber(),
                Math.min(pageable.getPageSize(), 100),
                Sort.by(Sort.Direction.ASC, "employeeNumber")
                        .and(Sort.by(Sort.Direction.ASC, "id")));

        return teacherRepository
                .findAllByMembership_School_Id(schoolId, safePageable)
                .map(TeacherResponse::new);
    }

    @Transactional(readOnly = true)
    public TeacherResponse getTeacher(
            Long schoolId,
            Long teacherId,
            Long requesterId,
            boolean platformAdmin) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        return new TeacherResponse(findTeacher(teacherId, schoolId));
    }

    @Transactional
    public TeacherResponse updateTeacher(
            Long schoolId,
            Long teacherId,
            Long requesterId,
            boolean platformAdmin,
            UpdateTeacherRequest request) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        TeacherProfile profile = lockTeacher(teacherId, schoolId);

        profile.setEmployeeNumber(request.employeeNumber());
        profile.setQualification(request.qualification());
        profile.setSpecialization(request.specialization());
        profile.setEmploymentDate(request.employmentDate());

        return new TeacherResponse(teacherRepository.save(profile));
    }

    @Transactional
    public void deleteTeacher(
            Long schoolId,
            Long teacherId,
            Long requesterId,
            boolean platformAdmin) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        teacherRepository.delete(lockTeacher(teacherId, schoolId));
    }

    private TeacherProfile lockTeacher(Long teacherId, Long schoolId) {
        return teacherRepository.findByIdAndMembership_School_IdForUpdate(
                teacherId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Teacher profile not found in this school."));
    }

    private TeacherProfile findTeacher(Long teacherId, Long schoolId) {

        return teacherRepository.findByIdAndMembership_School_Id(
                teacherId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Teacher profile not found in this school."));
    }

    private School getActiveSchoolForUpdate(Long schoolId) {
        School school = schoolRepository.findByIdForUpdate(schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This school is not active.");
        }
        return school;
    }

    private School getActiveSchool(Long schoolId) {

        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This school is not active.");
        }

        return school;
    }

    private void authorize(
            Long schoolId,
            Long requesterId,
            boolean platformAdmin) {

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
                    "Only active school administrators can manage teacher profiles.");
        }
    }
}