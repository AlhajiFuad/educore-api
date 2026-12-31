package com.educore.educore_api.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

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
public class FeePaymentService {

    private final FeePaymentRepository paymentRepository;
    private final StudentFeeAssignmentRepository assignmentRepository;
    private final SchoolRepository schoolRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final NotificationService notificationService;

    public FeePaymentService(
            FeePaymentRepository paymentRepository,
            StudentFeeAssignmentRepository assignmentRepository,
            SchoolRepository schoolRepository,
            SchoolMembershipRepository membershipRepository,
            NotificationService notificationService) {

        this.paymentRepository = paymentRepository;
        this.assignmentRepository = assignmentRepository;
        this.schoolRepository = schoolRepository;
        this.membershipRepository = membershipRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public FeePaymentResponse recordPayment(
            Long schoolId,
            Long assignmentId,
            Long requesterId,
            boolean platformAdmin,
            RecordFeePaymentRequest request) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        // Lock the assignment so concurrent payments cannot overpay it.
        StudentFeeAssignment assignment = assignmentRepository
                .findByIdForUpdate(assignmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Fee assignment not found."));

        validateAssignmentSchool(assignment, schoolId);

        if (assignment.isWaived() || assignment.getAmountDue().signum() == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "A waived fee cannot receive payments.");
        }

        LocalDate paymentDate = request.paymentDate() == null
                ? LocalDate.now()
                : request.paymentDate();

        if (paymentDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Payment date cannot be in the future.");
        }

        BigDecimal totalPaid = paymentRepository
                .sumCompletedPayments(assignmentId);

        BigDecimal outstanding = assignment.getAmountDue().subtract(totalPaid);

        if (request.amount().compareTo(outstanding) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment exceeds the outstanding balance of "
                            + outstanding.toPlainString() + " GHS.");
        }

        String receiptNumber = "EDU-" + UUID.randomUUID()
                .toString().replace("-", "").substring(0, 16).toUpperCase();

        FeePayment payment = new FeePayment(
                schoolId,
                assignment,
                receiptNumber,
                request.amount(),
                request.paymentMethod(),
                clean(request.referenceNumber()),
                clean(request.notes()),
                paymentDate,
                requesterId
        );

        FeePayment saved = paymentRepository.save(payment);
        StudentProfile student = assignment.getEnrollment().getStudent();

        notificationService.notifyStudentAndGuardians(
            student,
            NotificationType.FEE_PAYMENT,
            "Fee payment received",
            "A payment of GHS " + request.amount().toPlainString()
                + " was received for " + student.getAdmissionNumber()
                + ". Receipt: " + receiptNumber + ".");

        return new FeePaymentResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FeePaymentResponse> getAll(
            Long schoolId,
            Long requesterId,
            boolean platformAdmin) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        return paymentRepository
                .findAllBySchoolIdOrderByPaymentDateDescCreatedAtDesc(schoolId)
                .stream()
                .map(FeePaymentResponse::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<FeePaymentResponse> getAllPage(
            Long schoolId, Long requesterId, boolean platformAdmin, Pageable pageable) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        return paymentRepository.findAllBySchoolId(schoolId, paymentPageable(pageable))
                .map(FeePaymentResponse::new);
    }

    @Transactional(readOnly = true)
    public Page<FeePaymentResponse> getByAssignmentPage(
            Long schoolId, Long assignmentId, Long requesterId,
            boolean platformAdmin, Pageable pageable) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);
        getAssignment(assignmentId, schoolId);

        return paymentRepository.findAllByFeeAssignment_IdAndSchoolId(
                assignmentId, schoolId, paymentPageable(pageable))
                .map(FeePaymentResponse::new);
    }

    @Transactional(readOnly = true)
    public Page<FeePaymentResponse> getByStudentPage(
            Long schoolId, Long studentId, Long requesterId,
            boolean platformAdmin, Pageable pageable) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        return paymentRepository
                .findAllByFeeAssignment_Enrollment_Student_IdAndSchoolId(
                        studentId, schoolId, paymentPageable(pageable))
                .map(FeePaymentResponse::new);
    }

    private Pageable paymentPageable(Pageable pageable) {
        return PageRequest.of(
                pageable.getPageNumber(),
                Math.min(pageable.getPageSize(), 100),
                Sort.by(Sort.Direction.DESC, "paymentDate")
                        .and(Sort.by(Sort.Direction.DESC, "createdAt"))
                        .and(Sort.by(Sort.Direction.DESC, "id")));
    }

    @Transactional(readOnly = true)
    public List<FeePaymentResponse> getByAssignment(
            Long schoolId,
            Long assignmentId,
            Long requesterId,
            boolean platformAdmin) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        getAssignment(assignmentId, schoolId);

        return paymentRepository
                .findAllByFeeAssignment_IdAndSchoolIdOrderByPaymentDateDescCreatedAtDesc(
                        assignmentId, schoolId)
                .stream()
                .map(FeePaymentResponse::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeePaymentResponse> getByStudent(
            Long schoolId,
            Long studentId,
            Long requesterId,
            boolean platformAdmin) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        return paymentRepository
                .findAllByFeeAssignment_Enrollment_Student_IdAndSchoolIdOrderByPaymentDateDescCreatedAtDesc(
                        studentId, schoolId)
                .stream()
                .map(FeePaymentResponse::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public FeeBalanceResponse getBalance(
            Long schoolId,
            Long assignmentId,
            Long requesterId,
            boolean platformAdmin) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        StudentFeeAssignment assignment = getAssignment(assignmentId, schoolId);

        BigDecimal totalPaid = paymentRepository
                .sumCompletedPayments(assignmentId);

        return new FeeBalanceResponse(assignment, totalPaid);
    }

    @Transactional
    public FeePaymentResponse voidPayment(
            Long schoolId,
            Long paymentId,
            Long requesterId,
            boolean platformAdmin,
            String reason) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A reason is required to void a payment.");
        }

        // Read the assignment ID, then lock the assignment before the payment.
        FeePayment initialPayment = paymentRepository
                .findByIdAndSchoolId(paymentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Payment not found."));

        Long assignmentId = initialPayment.getFeeAssignment().getId();

        StudentFeeAssignment assignment = assignmentRepository
                .findByIdForUpdate(assignmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Fee assignment not found."));

        validateAssignmentSchool(assignment, schoolId);

        FeePayment payment = paymentRepository
                .findByIdAndSchoolIdForUpdate(paymentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Payment not found."));

        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This payment has already been voided.");
        }

        payment.voidPayment(
                requesterId,
                reason.trim(),
                LocalDateTime.now());

        return new FeePaymentResponse(paymentRepository.save(payment));
    }

    private StudentFeeAssignment getAssignment(
            Long assignmentId,
            Long schoolId) {

        StudentFeeAssignment assignment = assignmentRepository
                .findByIdAndEnrollment_Student_School_Id(
                        assignmentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Fee assignment not found."));

        return assignment;
    }

    private void validateAssignmentSchool(
            StudentFeeAssignment assignment,
            Long schoolId) {

        if (!assignment.getEnrollment().getStudent().getSchool()
                .getId().equals(schoolId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Fee assignment not found.");
        }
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
                    "Only active school administrators can manage payments.");
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}