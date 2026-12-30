package com.educore.educore_api.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.entity.*;
import com.educore.educore_api.enums.*;
import com.educore.educore_api.repository.*;

@Service
public class FeeStructureService {

    private final FeeStructureRepository repository;
    private final SchoolRepository schoolRepository;
    private final SchoolClassRepository classRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SchoolMembershipRepository membershipRepository;

    public FeeStructureService(
            FeeStructureRepository repository,
            SchoolRepository schoolRepository,
            SchoolClassRepository classRepository,
            AcademicYearRepository academicYearRepository,
            SchoolMembershipRepository membershipRepository) {

        this.repository = repository;
        this.schoolRepository = schoolRepository;
        this.classRepository = classRepository;
        this.academicYearRepository = academicYearRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional
    public FeeStructureResponse create(
            Long schoolId,
            Long requesterId,
            boolean platformAdmin,
            FeeStructureRequest request) {

        School school = getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        SchoolClass schoolClass = classRepository
            .findByIdAndSchool_Id(request.classId(), schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Class not found in this school."));

        AcademicYear academicYear = academicYearRepository
            .findById(request.academicYearId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Academic year not found."));

        if (!academicYear.getSchool().getId().equals(schoolId)
                || !schoolClass.getAcademicYear().getId()
                    .equals(academicYear.getId())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "The academic year must belong to this school and class.");
        }

        if (repository
                .existsBySchoolClass_IdAndAcademicYear_IdAndNameIgnoreCase(
                    schoolClass.getId(),
                    academicYear.getId(),
                    request.name().trim())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A fee with this name already exists for this class and academic year.");
        }

        FeeStructure fee = new FeeStructure(
            school,
            schoolClass,
            academicYear,
            request.name().trim(),
            request.category(),
            request.description(),
            request.amount(),
            request.dueDate()
        );

        return new FeeStructureResponse(repository.save(fee));
    }

    @Transactional(readOnly = true)
    public List<FeeStructureResponse> getAll(
            Long schoolId,
            Long requesterId,
            boolean platformAdmin) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        return repository.findAllBySchool_IdOrderByCreatedAtDesc(schoolId)
            .stream().map(FeeStructureResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public List<FeeStructureResponse> getByClass(
            Long schoolId,
            Long classId,
            Long requesterId,
            boolean platformAdmin) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        classRepository.findByIdAndSchool_Id(classId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Class not found in this school."));

        return repository
            .findAllBySchoolClass_IdAndAcademicYear_IdOrderByCreatedAtDesc(
                classId,
                classRepository.findByIdAndSchool_Id(classId, schoolId)
                    .orElseThrow().getAcademicYear().getId())
            .stream().map(FeeStructureResponse::new).toList();
    }

    @Transactional
    public FeeStructureResponse update(
            Long schoolId,
            Long feeId,
            Long requesterId,
            boolean platformAdmin,
            FeeStructureRequest request) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        FeeStructure fee = repository.findByIdAndSchool_Id(feeId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Fee structure not found."));

        if (!fee.getSchoolClass().getId().equals(request.classId())
                || !fee.getAcademicYear().getId()
                    .equals(request.academicYearId())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A fee structure cannot be moved to another class or academic year.");
        }

        if (repository
                .existsBySchoolClass_IdAndAcademicYear_IdAndNameIgnoreCaseAndIdNot(
                    request.classId(),
                    request.academicYearId(),
                    request.name().trim(),
                    feeId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A fee with this name already exists for this class and academic year.");
        }

        fee.update(
            request.name().trim(),
            request.category(),
            request.description(),
            request.amount(),
            request.dueDate()
        );

        return new FeeStructureResponse(repository.save(fee));
    }

    @Transactional
    public void delete(
            Long schoolId,
            Long feeId,
            Long requesterId,
            boolean platformAdmin) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        FeeStructure fee = repository.findByIdAndSchool_Id(feeId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Fee structure not found."));

        repository.delete(fee);
    }

    private School getSchool(Long schoolId) {
        School school = schoolRepository.findById(schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "This school is not active.");
        }

        return school;
    }

    private void authorize(
            Long schoolId,
            Long requesterId,
            boolean platformAdmin) {

        if (platformAdmin) return;

        SchoolMembership membership = membershipRepository
            .findByUser_IdAndSchool_Id(requesterId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN, "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getRole() != SchoolRole.SCHOOL_ADMIN) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only active school administrators can manage fee structures.");
        }
    }
}