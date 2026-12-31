package com.educore.educore_api.service;

import java.math.BigDecimal;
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
public class ParentPortalService {

    private final SchoolRepository schoolRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final StudentGuardianRepository guardianRepository;
    private final StudentProfileRepository studentRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final AssessmentScoreRepository scoreRepository;
    private final GradingBandRepository gradingBandRepository;
    private final StudentFeeAssignmentRepository feeAssignmentRepository;
    private final FeePaymentRepository feePaymentRepository;

    public ParentPortalService(
            SchoolRepository schoolRepository,
            SchoolMembershipRepository membershipRepository,
            StudentGuardianRepository guardianRepository,
            StudentProfileRepository studentRepository,
            StudentEnrollmentRepository enrollmentRepository,
            AttendanceRepository attendanceRepository,
            AssessmentScoreRepository scoreRepository,
            GradingBandRepository gradingBandRepository,
            StudentFeeAssignmentRepository feeAssignmentRepository,
            FeePaymentRepository feePaymentRepository) {

        this.schoolRepository = schoolRepository;
        this.membershipRepository = membershipRepository;
        this.guardianRepository = guardianRepository;
        this.studentRepository = studentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.scoreRepository = scoreRepository;
        this.gradingBandRepository = gradingBandRepository;
        this.feeAssignmentRepository = feeAssignmentRepository;
        this.feePaymentRepository = feePaymentRepository;
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> getLinkedStudents(
            Long schoolId, Long requesterId) {

        getActiveSchool(schoolId);
        SchoolMembership parent = getActiveParentMembership(
                schoolId, requesterId);

        return guardianRepository
                .findAllByParentMembership_IdAndSchool_IdAndCanAccessPortalTrue(
                        parent.getId(), schoolId)
                .stream()
                .map(guardian -> new StudentResponse(guardian.getStudent()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<StudentResponse> getLinkedStudentsPage(
            Long schoolId, Long requesterId, int page, int size) {

        getActiveSchool(schoolId);
        SchoolMembership parent = getActiveParentMembership(
                schoolId, requesterId);
        validatePage(page, size);

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.ASC, "createdAt")
                        .and(Sort.by(Sort.Direction.ASC, "id")));

        return guardianRepository
                .findAllByParentMembership_IdAndSchool_IdAndCanAccessPortalTrue(
                        parent.getId(), schoolId, pageable)
                .map(guardian -> new StudentResponse(guardian.getStudent()));
    }

    @Transactional(readOnly = true)
    public ParentStudentResponse getLinkedStudent(
            Long schoolId, Long studentId, Long requesterId) {

        getActiveSchool(schoolId);
        requireStudentAccess(schoolId, studentId, requesterId);

        StudentProfile student = studentRepository
                .findByIdAndSchool_Id(studentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Student not found."));

        List<StudentEnrollmentResponse> enrollments =
                enrollmentRepository.findAllByStudent_IdOrderByEnrolledAtDesc(
                        studentId)
                .stream()
                .map(StudentEnrollmentResponse::new)
                .toList();

        return new ParentStudentResponse(
                new StudentResponse(student), enrollments);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getStudentAttendance(
            Long schoolId, Long studentId, Long requesterId) {

        getActiveSchool(schoolId);
        requireStudentAccess(schoolId, studentId, requesterId);

        return attendanceRepository
                .findAllByStudentEnrollment_Student_IdAndStudentEnrollment_SchoolClass_School_IdOrderByAttendanceDateDesc(
                        studentId, schoolId)
                .stream()
                .map(AttendanceResponse::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AssessmentScoreResponse> getStudentResults(
            Long schoolId, Long studentId, Long requesterId) {

        getActiveSchool(schoolId);
        requireStudentAccess(schoolId, studentId, requesterId);

        List<StudentEnrollment> enrollments =
                enrollmentRepository.findAllByStudent_IdOrderByEnrolledAtDesc(
                        studentId);

        return enrollments.stream()
                .flatMap(enrollment ->
                        scoreRepository
                                .findAllByStudentEnrollment_IdOrderByAssessment_AssessmentDateDesc(
                                        enrollment.getId())
                                .stream())
                .map(this::toScoreResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<AttendanceResponse> getStudentAttendancePage(
            Long schoolId,
            Long studentId,
            Long requesterId,
            int page,
            int size) {

        getActiveSchool(schoolId);
        requireStudentAccess(schoolId, studentId, requesterId);
        validatePage(page, size);

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "attendanceDate")
                        .and(Sort.by(Sort.Direction.DESC, "id")));

        return attendanceRepository
                .findAllByStudentEnrollment_Student_IdAndStudentEnrollment_SchoolClass_School_Id(
                        studentId, schoolId, pageable)
                .map(AttendanceResponse::new);
    }

    @Transactional(readOnly = true)
    public Page<AssessmentScoreResponse> getStudentResultsPage(
            Long schoolId,
            Long studentId,
            Long requesterId,
            int page,
            int size) {

        getActiveSchool(schoolId);
        requireStudentAccess(schoolId, studentId, requesterId);
        validatePage(page, size);

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "assessment.assessmentDate")
                        .and(Sort.by(Sort.Direction.DESC, "id")));

        return scoreRepository
                .findAllByStudentEnrollment_Student_IdAndStudentEnrollment_SchoolClass_School_Id(
                        studentId, schoolId, pageable)
                .map(this::toScoreResponse);
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be zero or greater and size must be positive.");
        }
    }

    @Transactional(readOnly = true)
    public Page<ParentFeeAssignmentSummaryResponse> getStudentFeesPage(
            Long schoolId,
            Long studentId,
            Long requesterId,
            int page,
            int size) {

        getActiveSchool(schoolId);
        requireStudentAccess(schoolId, studentId, requesterId);
        validatePage(page, size);

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.DESC, "id")));

        return feeAssignmentRepository
                .findAllByEnrollment_Student_IdAndEnrollment_Student_School_Id(
                        studentId, schoolId, pageable)
                .map(assignment -> {
                    BigDecimal totalPaid =
                            feePaymentRepository.sumCompletedPayments(
                                    assignment.getId());

                    return new ParentFeeAssignmentSummaryResponse(
                            new StudentFeeAssignmentResponse(assignment),
                            new FeeBalanceResponse(assignment, totalPaid));
                });
    }

    @Transactional(readOnly = true)
    public Page<FeePaymentResponse> getStudentFeePaymentsPage(
            Long schoolId,
            Long studentId,
            Long assignmentId,
            Long requesterId,
            int page,
            int size) {

        getActiveSchool(schoolId);
        requireStudentAccess(schoolId, studentId, requesterId);
        validatePage(page, size);

        StudentFeeAssignment assignment = feeAssignmentRepository
                .findByIdAndEnrollment_Student_School_Id(
                        assignmentId, schoolId)
                .filter(item -> item.getEnrollment().getStudent()
                        .getId().equals(studentId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Fee assignment not found for this student."));

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "paymentDate")
                        .and(Sort.by(Sort.Direction.DESC, "createdAt"))
                        .and(Sort.by(Sort.Direction.DESC, "id")));

        return feePaymentRepository
                .findAllByFeeAssignment_IdAndSchoolId(
                        assignment.getId(), schoolId, pageable)
                .map(FeePaymentResponse::new);
    }

    @Transactional(readOnly = true)
    public ParentStudentFeesResponse getStudentFees(
            Long schoolId, Long studentId, Long requesterId) {

        getActiveSchool(schoolId);
        requireStudentAccess(schoolId, studentId, requesterId);

        StudentProfile student = studentRepository
                .findByIdAndSchool_Id(studentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Student not found."));

        List<ParentFeeAssignmentResponse> feeAssignments =
                feeAssignmentRepository
                        .findAllByEnrollment_Student_IdOrderByCreatedAtDesc(
                                studentId)
                        .stream()
                        .map(assignment -> {
                            BigDecimal totalPaid =
                                    feePaymentRepository.sumCompletedPayments(
                                            assignment.getId());

                            FeeBalanceResponse balance =
                                    new FeeBalanceResponse(
                                            assignment, totalPaid);

                            List<FeePaymentResponse> payments =
                                    feePaymentRepository
                                            .findAllByFeeAssignment_IdAndSchoolIdOrderByPaymentDateDescCreatedAtDesc(
                                                    assignment.getId(),
                                                    schoolId)
                                            .stream()
                                            .map(FeePaymentResponse::new)
                                            .toList();

                            return new ParentFeeAssignmentResponse(
                                    new StudentFeeAssignmentResponse(assignment),
                                    balance,
                                    payments);
                        })
                        .toList();

        return new ParentStudentFeesResponse(
                student.getId(),
                student.getAdmissionNumber(),
                feeAssignments);
    }

    private SchoolMembership requireStudentAccess(
            Long schoolId, Long studentId, Long requesterId) {

        SchoolMembership parent = getActiveParentMembership(
                schoolId, requesterId);

        guardianRepository
                .findByParentMembership_User_IdAndStudent_IdAndSchool_IdAndCanAccessPortalTrue(
                        requesterId, studentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not have portal access to this student."));

        return parent;
    }

    private SchoolMembership getActiveParentMembership(
            Long schoolId, Long requesterId) {

        SchoolMembership membership = membershipRepository
                .findByUser_IdAndSchool_Id(requesterId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getRole() != SchoolRole.PARENT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "An active parent membership is required.");
        }

        return membership;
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

    private AssessmentScoreResponse toScoreResponse(AssessmentScore score) {
        BigDecimal percentage = score.getScore()
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        score.getAssessment().getMaxScore(),
                        2,
                        java.math.RoundingMode.HALF_UP);

        Long schoolId = score.getAssessment()
                .getClassSubject()
                .getSchoolClass()
                .getSchool()
                .getId();

        GradingBand band = gradingBandRepository
                .findFirstBySchool_IdAndMinimumPercentageLessThanEqualAndMaximumPercentageGreaterThanEqual(
                        schoolId, percentage, percentage)
                .orElse(null);

        return new AssessmentScoreResponse(
                score,
                band == null ? null : band.getGrade(),
                band == null ? null : band.getRemark());
    }
}
