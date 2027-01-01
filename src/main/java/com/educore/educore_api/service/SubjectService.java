package com.educore.educore_api.service;

import java.util.List;
import java.util.Locale;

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
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final SchoolRepository schoolRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final SchoolClassRepository classRepository;
    private final AssessmentRepository assessmentRepository;
    private final TimetableEntryRepository timetableRepository;
    private final StudentReportCardSubjectRepository reportCardSubjectRepository;

    public SubjectService(
            SubjectRepository subjectRepository,
            ClassSubjectRepository classSubjectRepository,
            SchoolRepository schoolRepository,
            SchoolMembershipRepository membershipRepository,
            SchoolClassRepository classRepository,
            AssessmentRepository assessmentRepository,
            TimetableEntryRepository timetableRepository,
            StudentReportCardSubjectRepository reportCardSubjectRepository) {
        this.subjectRepository = subjectRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.schoolRepository = schoolRepository;
        this.membershipRepository = membershipRepository;
        this.classRepository = classRepository;
        this.assessmentRepository = assessmentRepository;
        this.timetableRepository = timetableRepository;
        this.reportCardSubjectRepository = reportCardSubjectRepository;
    }

    @Transactional
    public SubjectResponse createSubject(
            Long schoolId, Long requesterId, boolean platformAdmin,
            CreateSubjectRequest request) {

        lockSchool(schoolId);
        School school = getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        String code = normalizeCode(request.code());
        String name = request.name().trim();

        if (subjectRepository.existsBySchool_IdAndCodeIgnoreCase(schoolId, code)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "That subject code is already in use.");
        }

        if (subjectRepository.existsBySchool_IdAndNameIgnoreCase(schoolId, name)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "That subject name already exists.");
        }

        Subject subject = new Subject(
            school, code, name, request.description());

        return new SubjectResponse(subjectRepository.save(subject));
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> getSubjects(
            Long schoolId, Long requesterId, boolean platformAdmin) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        return subjectRepository.findAllBySchool_IdOrderByNameAsc(schoolId)
            .stream().map(SubjectResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<SubjectResponse> getSubjectsPage(
            Long schoolId, Long requesterId, boolean platformAdmin,
            Pageable pageable) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);
        Pageable safePage = PageRequest.of(
            Math.max(0, pageable.getPageNumber()),
            Math.min(Math.max(1, pageable.getPageSize()), 100),
            Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id")));

        return subjectRepository.findAllBySchool_Id(schoolId, safePage)
            .map(SubjectResponse::new);
    }

    @Transactional(readOnly = true)
    public Page<ClassSubjectResponse> getClassSubjectsPage(
            Long schoolId, Long classId, Long requesterId,
            boolean platformAdmin, Pageable pageable) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);
        classRepository.findByIdAndSchool_Id(classId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Class not found in this school."));

        Pageable safePage = PageRequest.of(
            Math.max(0, pageable.getPageNumber()),
            Math.min(Math.max(1, pageable.getPageSize()), 100),
            Sort.by(Sort.Order.asc("subject.name"), Sort.Order.asc("id")));

        return classSubjectRepository.findAllBySchoolClass_Id(classId, safePage)
            .map(ClassSubjectResponse::new);
    }

    @Transactional(readOnly = true)
    public SubjectResponse getSubject(
            Long schoolId, Long subjectId,
            Long requesterId, boolean platformAdmin) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        return new SubjectResponse(findSubject(subjectId, schoolId));
    }

    @Transactional
    public SubjectResponse updateSubject(
            Long schoolId, Long subjectId, Long requesterId,
            boolean platformAdmin, UpdateSubjectRequest request) {

        lockSchool(schoolId);
        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        Subject subject = findSubject(subjectId, schoolId);
        String code = normalizeCode(request.code());
        String name = request.name().trim();

        if (subjectRepository.existsBySchool_IdAndCodeIgnoreCaseAndIdNot(
                schoolId, code, subjectId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "That subject code is already in use.");
        }

        if (subjectRepository.existsBySchool_IdAndNameIgnoreCaseAndIdNot(
                schoolId, name, subjectId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "That subject name already exists.");
        }

        subject.setCode(code);
        subject.setName(name);
        subject.setDescription(request.description());

        return new SubjectResponse(subjectRepository.save(subject));
    }

    @Transactional
    public void deleteSubject(
            Long schoolId, Long subjectId,
            Long requesterId, boolean platformAdmin) {

        lockSchool(schoolId);
        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        Subject subject = findSubject(subjectId, schoolId);

        if (classSubjectRepository.existsBySubject_Id(subjectId)
                || reportCardSubjectRepository.existsBySubject_Id(subjectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A subject assigned to classes or referenced by report cards cannot be deleted.");
        }

        subjectRepository.delete(subject);
    }

    @Transactional
    public ClassSubjectResponse assignSubjectToClass(
            Long schoolId, Long classId, Long requesterId,
            boolean platformAdmin, ClassSubjectRequest request) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        SchoolClass schoolClass = classRepository
            .findByIdAndSchool_Id(classId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Class not found in this school."));

        Subject subject = findSubject(request.subjectId(), schoolId);

        if (classSubjectRepository.existsBySchoolClass_IdAndSubject_Id(
                classId, subject.getId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This subject is already assigned to the class.");
        }

        ClassSubject assignment =
            new ClassSubject(schoolClass, subject);

        return new ClassSubjectResponse(
            classSubjectRepository.save(assignment));
    }

    @Transactional(readOnly = true)
    public List<ClassSubjectResponse> getClassSubjects(
            Long schoolId, Long classId,
            Long requesterId, boolean platformAdmin) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        classRepository.findByIdAndSchool_Id(classId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Class not found in this school."));

        return classSubjectRepository
            .findAllBySchoolClass_IdOrderBySubject_NameAsc(classId)
            .stream().map(ClassSubjectResponse::new).toList();
    }

    @Transactional
    public void removeSubjectFromClass(
            Long schoolId, Long classId, Long assignmentId,
            Long requesterId, boolean platformAdmin) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        classRepository.findByIdAndSchool_Id(classId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Class not found in this school."));

        ClassSubject assignment = classSubjectRepository
            .findByIdAndSchoolClass_Id(assignmentId, classId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Class subject assignment not found."));

        Long classSubjectId = assignment.getId();

        if (assessmentRepository.existsByClassSubject_Id(classSubjectId)
                || timetableRepository.existsByClassSubject_Id(classSubjectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A class subject with assessments or timetable entries cannot be removed.");
        }

        classSubjectRepository.delete(assignment);
    }

    private void lockSchool(Long schoolId) {
        schoolRepository.findByIdForUpdate(schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "School not found."));
    }

    private Subject findSubject(Long subjectId, Long schoolId) {
        return subjectRepository.findByIdAndSchool_Id(subjectId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Subject not found in this school."));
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

    private void authorize(
            Long schoolId, Long requesterId, boolean platformAdmin) {

        if (platformAdmin) return;

        SchoolMembership membership = membershipRepository
            .findByUser_IdAndSchool_Id(requesterId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN, "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getRole() != SchoolRole.SCHOOL_ADMIN) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only active school administrators can manage subjects.");
        }
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}