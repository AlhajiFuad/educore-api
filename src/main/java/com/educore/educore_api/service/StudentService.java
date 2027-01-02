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
public class StudentService {

    private final StudentProfileRepository studentRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final SchoolRepository schoolRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SchoolClassRepository classRepository;

    public StudentService(
            StudentProfileRepository studentRepository,
            StudentEnrollmentRepository enrollmentRepository,
            SchoolMembershipRepository membershipRepository,
            SchoolRepository schoolRepository,
            AcademicYearRepository academicYearRepository,
            SchoolClassRepository classRepository) {
        this.studentRepository = studentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.membershipRepository = membershipRepository;
        this.schoolRepository = schoolRepository;
        this.academicYearRepository = academicYearRepository;
        this.classRepository = classRepository;
    }

    @Transactional
    public StudentResponse createStudent(
            Long schoolId, Long requesterId, boolean platformAdmin,
            CreateStudentRequest request) {

        School school = getActiveSchoolForUpdate(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        SchoolMembership membership = membershipRepository
                .findByIdAndSchoolIdForUpdate(request.membershipId(), schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Student membership not found in this school."));

        if (membership.getRole() != SchoolRole.STUDENT
                || membership.getStatus() != MembershipStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only active student memberships can have student profiles.");
        }

        if (studentRepository.existsByMembership_Id(membership.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A student profile already exists for this membership.");
        }

        if (studentRepository.existsBySchool_IdAndAdmissionNumberIgnoreCaseAndIdNot(
                schoolId, request.admissionNumber(), -1L)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "That admission number is already in use.");
        }

        StudentProfile student = new StudentProfile(
                membership, school, request.admissionNumber(),
                request.dateOfBirth(), request.gender(),
                request.guardianName(), request.guardianPhone(),
                request.guardianEmail(), request.address());

        return new StudentResponse(studentRepository.save(student));
    }

    @Transactional
    public StudentResponse registerStudent(
            Long schoolId, Long requesterId, boolean platformAdmin,
            RegisterStudentRequest request) {

        School school = getActiveSchoolForUpdate(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        if (studentRepository.existsBySchool_IdAndAdmissionNumberIgnoreCaseAndIdNot(
                schoolId, request.admissionNumber(), -1L)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "That admission number is already in use.");
        }

        StudentProfile student = new StudentProfile(
                request.fullName().trim(), school, request.admissionNumber().trim(),
                request.dateOfBirth(), request.gender(),
                request.guardianName(), request.guardianPhone(),
                request.guardianEmail(), request.address());

        return new StudentResponse(studentRepository.save(student));
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> getStudents(
            Long schoolId, Long requesterId, boolean platformAdmin) {
        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        return studentRepository.findAllBySchool_IdOrderByAdmissionNumberAsc(schoolId)
                .stream().map(StudentResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<StudentResponse> getStudentsPage(
            Long schoolId, Long requesterId, boolean platformAdmin, Pageable pageable) {
        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        Pageable safePageable = PageRequest.of(
                pageable.getPageNumber(),
                Math.min(pageable.getPageSize(), 100),
                Sort.by(Sort.Direction.ASC, "admissionNumber"));

        return studentRepository.findAllBySchool_Id(schoolId, safePageable)
                .map(StudentResponse::new);
    }

    @Transactional(readOnly = true)
    public StudentResponse getStudent(
            Long schoolId, Long studentId, Long requesterId, boolean platformAdmin) {
        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);
        return new StudentResponse(findStudent(studentId, schoolId));
    }

    @Transactional
    public StudentResponse updateStudent(
            Long schoolId, Long studentId, Long requesterId,
            boolean platformAdmin, UpdateStudentRequest request) {
        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        StudentProfile student = findStudent(studentId, schoolId);

        if (studentRepository.existsBySchool_IdAndAdmissionNumberIgnoreCaseAndIdNot(
                schoolId, request.admissionNumber(), studentId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "That admission number is already in use.");
        }

        student.setAdmissionNumber(request.admissionNumber());
        student.setDateOfBirth(request.dateOfBirth());
        student.setGender(request.gender());
        student.setGuardianName(request.guardianName());
        student.setGuardianPhone(request.guardianPhone());
        student.setGuardianEmail(request.guardianEmail());
        student.setAddress(request.address());

        return new StudentResponse(studentRepository.save(student));
    }

    @Transactional
    public void deleteStudent(
            Long schoolId, Long studentId, Long requesterId, boolean platformAdmin) {
        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        StudentProfile student = lockStudentForEnrollment(studentId, schoolId);

        if (enrollmentRepository.existsByStudent_Id(studentId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A student with enrollment history cannot be deleted.");
        }

        studentRepository.delete(student);
    }

    @Transactional
    public StudentEnrollmentResponse enrollStudent(
            Long schoolId, Long studentId, Long requesterId,
            boolean platformAdmin, CreateStudentEnrollmentRequest request) {
        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        StudentProfile student = lockStudentForEnrollment(studentId, schoolId);

        AcademicYear year = academicYearRepository
                .findByIdAndSchool_Id(request.academicYearId(), schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Academic year not found in this school."));

        SchoolClass schoolClass = classRepository
                .findByIdAndSchool_Id(request.classId(), schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Class not found in this school."));

        if (!schoolClass.getAcademicYear().getId().equals(year.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The selected class does not belong to the selected academic year.");
        }

        if (enrollmentRepository.existsByStudent_IdAndAcademicYear_IdAndStatus(
                studentId, year.getId(), EnrollmentStatus.ACTIVE)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This student already has an active enrolment for that academic year.");
        }

        StudentEnrollment enrollment =
                new StudentEnrollment(student, schoolClass, year);

        return new StudentEnrollmentResponse(enrollmentRepository.save(enrollment));
    }

    @Transactional(readOnly = true)
    public List<StudentEnrollmentResponse> getEnrollments(
            Long schoolId, Long studentId, Long requesterId, boolean platformAdmin) {
        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);
        findStudent(studentId, schoolId);

        return enrollmentRepository.findAllByStudent_IdOrderByEnrolledAtDesc(studentId)
                .stream().map(StudentEnrollmentResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<StudentEnrollmentResponse> getEnrollmentsPage(
            Long schoolId,
            Long studentId,
            Long requesterId,
            boolean platformAdmin,
            int page,
            int size) {

        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);
        findStudent(studentId, schoolId);

        if (page < 0 || size < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be zero or greater and size must be positive.");
        }

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "enrolledAt")
                        .and(Sort.by(Sort.Direction.DESC, "id")));

        return enrollmentRepository
                .findAllByStudent_IdAndStudent_School_Id(
                        studentId, schoolId, pageable)
                .map(StudentEnrollmentResponse::new);
    }

    @Transactional
    public StudentEnrollmentResponse updateEnrollmentStatus(
            Long schoolId, Long studentId, Long enrollmentId,
            Long requesterId, boolean platformAdmin,
            UpdateStudentEnrollmentStatusRequest request) {
        getActiveSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);
        lockStudentForEnrollment(studentId, schoolId);

        StudentEnrollment enrollment = enrollmentRepository
                .findByIdAndStudent_Id(enrollmentId, studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Student enrolment not found."));

        if (request.status() == EnrollmentStatus.ACTIVE
                && enrollment.getStatus() != EnrollmentStatus.ACTIVE
                && enrollmentRepository.existsByStudent_IdAndAcademicYear_IdAndStatus(
                        studentId, enrollment.getAcademicYear().getId(),
                        EnrollmentStatus.ACTIVE)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This student already has another active enrolment for that academic year.");
        }

        enrollment.setStatus(request.status());
        return new StudentEnrollmentResponse(enrollmentRepository.save(enrollment));
    }

    private StudentProfile lockStudentForEnrollment(Long studentId, Long schoolId) {
        return studentRepository.findByIdAndSchool_IdForUpdate(studentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Student not found in this school."));
    }

    private StudentProfile findStudent(Long studentId, Long schoolId) {
        return studentRepository.findByIdAndSchool_Id(studentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Student not found in this school."));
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
                        HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This school is not active.");
        }
        return school;
    }

    private void authorize(Long schoolId, Long requesterId, boolean platformAdmin) {
        if (platformAdmin) return;

        SchoolMembership membership = membershipRepository
                .findByUser_IdAndSchool_Id(requesterId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getRole() != SchoolRole.SCHOOL_ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only active school administrators can manage student records.");
        }
    }
}
