package com.educore.educore_api.service;

import java.time.LocalDate;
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
public class AcademicStructureService {

    private final SchoolRepository schoolRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final AcademicYearRepository yearRepository;
    private final AcademicTermRepository termRepository;
    private final SchoolClassRepository classRepository;
    private final TeacherProfileRepository teacherRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final FeeStructureRepository feeStructureRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final StudentReportCardRepository reportCardRepository;

    public AcademicStructureService(
            SchoolRepository schoolRepository,
            SchoolMembershipRepository membershipRepository,
            AcademicYearRepository yearRepository,
            AcademicTermRepository termRepository,
            SchoolClassRepository classRepository,
            TeacherProfileRepository teacherRepository,
            StudentEnrollmentRepository enrollmentRepository,
            FeeStructureRepository feeStructureRepository,
            ClassSubjectRepository classSubjectRepository,
            StudentReportCardRepository reportCardRepository) {
        this.schoolRepository = schoolRepository;
        this.membershipRepository = membershipRepository;
        this.yearRepository = yearRepository;
        this.termRepository = termRepository;
        this.classRepository = classRepository;
        this.teacherRepository = teacherRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.feeStructureRepository = feeStructureRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.reportCardRepository = reportCardRepository;
    }

    // ACADEMIC YEARS

    @Transactional
    public AcademicYearResponse createYear(
            Long schoolId, Long userId, boolean platformAdmin,
            CreateAcademicYearRequest request) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);
        validateDates(request.startDate(), request.endDate());

        AcademicYear year = new AcademicYear(
                getSchool(schoolId),
                request.name().trim(),
                request.startDate(),
                request.endDate());

        return new AcademicYearResponse(yearRepository.save(year));
    }

    @Transactional(readOnly = true)
    public List<AcademicYearResponse> getYears(
            Long schoolId, Long userId, boolean platformAdmin) {

        authorize(schoolId, userId, platformAdmin);

        return yearRepository.findAllBySchool_IdOrderByStartDateDesc(schoolId)
                .stream().map(AcademicYearResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<AcademicYearResponse> getYearsPage(
            Long schoolId, Long userId, boolean platformAdmin,
            Pageable pageable) {

        authorize(schoolId, userId, platformAdmin);
        Pageable safePage = PageRequest.of(
                Math.max(0, pageable.getPageNumber()),
                Math.min(Math.max(1, pageable.getPageSize()), 100),
                Sort.by(Sort.Order.desc("startDate"), Sort.Order.desc("id")));

        return yearRepository.findAllBySchool_Id(schoolId, safePage)
                .map(AcademicYearResponse::new);
    }

    @Transactional
    public AcademicYearResponse updateYear(
            Long schoolId, Long yearId, Long userId,
            boolean platformAdmin, UpdateAcademicYearRequest request) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);
        validateDates(request.startDate(), request.endDate());

        AcademicYear year = getYear(schoolId, yearId);
        year.setName(request.name().trim());
        year.setStartDate(request.startDate());
        year.setEndDate(request.endDate());

        return new AcademicYearResponse(yearRepository.save(year));
    }

    @Transactional
    public AcademicYearResponse activateYear(
            Long schoolId, Long yearId, Long userId,
            boolean platformAdmin) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);

        schoolRepository.findByIdForUpdate(schoolId)
                .orElseThrow(() -> notFound("School not found."));

        AcademicYear year = getYear(schoolId, yearId);

        yearRepository.findFirstBySchool_IdAndActiveTrue(schoolId)
                .filter(current -> !current.getId().equals(yearId))
                .ifPresent(current -> {
                    current.setActive(false);
                    yearRepository.save(current);
                });

        year.setActive(true);
        return new AcademicYearResponse(yearRepository.save(year));
    }

    @Transactional
    public void deleteYear(
            Long schoolId, Long yearId, Long userId,
            boolean platformAdmin) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);
        AcademicYear year = getYear(schoolId, yearId);

        if (year.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Deactivate the academic year before deleting it.");
        }

        if (termRepository.existsByAcademicYear_Id(yearId)
                || classRepository.existsByAcademicYear_Id(yearId)
                || enrollmentRepository.existsByAcademicYear_Id(yearId)
                || feeStructureRepository.existsByAcademicYear_Id(yearId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An academic year with terms, classes, enrollments or fee structures cannot be deleted.");
        }

        yearRepository.delete(year);
    }

    // TERMS

    @Transactional
    public AcademicTermResponse createTerm(
            Long schoolId, Long yearId, Long userId,
            boolean platformAdmin, CreateAcademicTermRequest request) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);

        AcademicYear year = getYear(schoolId, yearId);
        validateTermDates(year, request.startDate(), request.endDate());

        AcademicTerm term = new AcademicTerm(
                year, request.name().trim(),
                request.startDate(), request.endDate());

        return new AcademicTermResponse(termRepository.save(term));
    }

    @Transactional(readOnly = true)
    public List<AcademicTermResponse> getTerms(
            Long schoolId, Long yearId, Long userId,
            boolean platformAdmin) {

        authorize(schoolId, userId, platformAdmin);
        getYear(schoolId, yearId);

        return termRepository
                .findAllByAcademicYear_IdOrderByStartDateAsc(yearId)
                .stream().map(AcademicTermResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<AcademicTermResponse> getTermsPage(
            Long schoolId, Long yearId, Long userId,
            boolean platformAdmin, Pageable pageable) {

        authorize(schoolId, userId, platformAdmin);
        getYear(schoolId, yearId);
        Pageable safePage = PageRequest.of(
                Math.max(0, pageable.getPageNumber()),
                Math.min(Math.max(1, pageable.getPageSize()), 100),
                Sort.by(Sort.Order.asc("startDate"), Sort.Order.asc("id")));

        return termRepository.findAllByAcademicYear_Id(yearId, safePage)
                .map(AcademicTermResponse::new);
    }

    @Transactional
    public AcademicTermResponse updateTerm(
            Long schoolId, Long yearId, Long termId,
            Long userId, boolean platformAdmin,
            UpdateAcademicTermRequest request) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);

        AcademicYear year = getYear(schoolId, yearId);
        validateTermDates(year, request.startDate(), request.endDate());

        AcademicTerm term = termRepository
                .findByIdAndAcademicYear_Id(termId, yearId)
                .orElseThrow(() -> notFound("Academic term not found."));

        term.setName(request.name().trim());
        term.setStartDate(request.startDate());
        term.setEndDate(request.endDate());

        return new AcademicTermResponse(termRepository.save(term));
    }

    @Transactional
    public void deleteTerm(
            Long schoolId, Long yearId, Long termId,
            Long userId, boolean platformAdmin) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);
        getYear(schoolId, yearId);

        AcademicTerm term = termRepository
                .findByIdAndAcademicYear_Id(termId, yearId)
                .orElseThrow(() -> notFound("Academic term not found."));

        if (reportCardRepository.existsByAcademicTerm_Id(termId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An academic term with report cards cannot be deleted.");
        }

        termRepository.delete(term);
    }

    // CLASSES

    @Transactional
    public SchoolClassResponse createClass(
            Long schoolId, Long userId, boolean platformAdmin,
            CreateSchoolClassRequest request) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);

        AcademicYear year = getYear(schoolId, request.academicYearId());

        SchoolClass schoolClass = new SchoolClass(
                getSchool(schoolId),
                year,
                request.name().trim(),
                request.level().trim(),
                cleanStream(request.stream()));

        return new SchoolClassResponse(classRepository.save(schoolClass));
    }

    @Transactional(readOnly = true)
    public List<SchoolClassResponse> getClasses(
            Long schoolId, Long userId, boolean platformAdmin) {

        authorize(schoolId, userId, platformAdmin);

        return classRepository.findAllBySchool_IdOrderByLevelAscNameAsc(schoolId)
                .stream().map(SchoolClassResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<SchoolClassResponse> getClassesPage(
            Long schoolId, Long userId, boolean platformAdmin,
            Pageable pageable) {

        authorize(schoolId, userId, platformAdmin);
        Pageable safePage = PageRequest.of(
            Math.max(0, pageable.getPageNumber()),
            Math.min(Math.max(1, pageable.getPageSize()), 100),
            Sort.by(Sort.Order.asc("level"), Sort.Order.asc("name"),
                    Sort.Order.asc("id")));

        return classRepository.findAllBySchool_Id(schoolId, safePage)
            .map(SchoolClassResponse::new);
    }

    @Transactional
    public SchoolClassResponse updateClass(
            Long schoolId, Long classId, Long userId,
            boolean platformAdmin, UpdateSchoolClassRequest request) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);

        SchoolClass schoolClass = getClass(schoolId, classId);
        schoolClass.setName(request.name().trim());
        schoolClass.setLevel(request.level().trim());
        schoolClass.setStream(cleanStream(request.stream()));

        return new SchoolClassResponse(classRepository.save(schoolClass));
    }

    @Transactional
    public SchoolClassResponse assignTeacher(
            Long schoolId, Long classId, Long userId,
            boolean platformAdmin, AssignClassTeacherRequest request) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);

        SchoolClass schoolClass = getClass(schoolId, classId);

        TeacherProfile teacher = teacherRepository
                .findByIdAndMembership_School_Id(request.teacherId(), schoolId)
                .orElseThrow(() -> notFound(
                        "Teacher profile not found in this school."));

        if (teacher.getMembership().getStatus() != MembershipStatus.ACTIVE
                || teacher.getMembership().getRole() != SchoolRole.TEACHER) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only active teacher memberships can be assigned to classes.");
        }

        schoolClass.setClassTeacher(teacher);

        return new SchoolClassResponse(classRepository.save(schoolClass));
    }

    @Transactional
    public void removeClassTeacher(
            Long schoolId, Long classId, Long userId,
            boolean platformAdmin) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);

        SchoolClass schoolClass = getClass(schoolId, classId);
        schoolClass.setClassTeacher(null);
        classRepository.save(schoolClass);
    }

    @Transactional
    public void deleteClass(
            Long schoolId, Long classId, Long userId,
            boolean platformAdmin) {

        authorize(schoolId, userId, platformAdmin);

        lockSchool(schoolId);
        getClass(schoolId, classId);

        if (enrollmentRepository.existsBySchoolClass_Id(classId)
                || classSubjectRepository.existsBySchoolClass_Id(classId)
                || feeStructureRepository.existsBySchoolClass_Id(classId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A class with enrollments, subject assignments or fee structures cannot be deleted.");
        }

        classRepository.delete(getClass(schoolId, classId));
    }

    // HELPERS

    private School lockSchool(Long schoolId) {
        School school = schoolRepository.findByIdForUpdate(schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This school is not active.");
        }

        return school;
    }

    private School getSchool(Long schoolId) {
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> notFound("School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This school is not active.");
        }

        return school;
    }

    private AcademicYear getYear(Long schoolId, Long yearId) {
        getSchool(schoolId);

        return yearRepository.findByIdAndSchool_Id(yearId, schoolId)
                .orElseThrow(() -> notFound(
                        "Academic year not found in this school."));
    }

    private SchoolClass getClass(Long schoolId, Long classId) {
        return classRepository.findByIdAndSchool_Id(classId, schoolId)
                .orElseThrow(() -> notFound(
                        "Class not found in this school."));
    }

    private void authorize(
            Long schoolId, Long userId, boolean platformAdmin) {

        getSchool(schoolId);

        if (platformAdmin) {
            return;
        }

        SchoolMembership membership = membershipRepository
                .findByUser_IdAndSchool_Id(userId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getRole() != SchoolRole.SCHOOL_ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only active school administrators can manage academic records.");
        }
    }

    private void validateDates(LocalDate start, LocalDate end) {
        if (!end.isAfter(start)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date must be after start date.");
        }
    }

    private void validateTermDates(
            AcademicYear year, LocalDate start, LocalDate end) {

        validateDates(start, end);

        if (start.isBefore(year.getStartDate())
                || end.isAfter(year.getEndDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Term dates must fall within the academic year.");
        }
    }

    private String cleanStream(String stream) {
        return stream == null || stream.isBlank() ? null : stream.trim();
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}