
package com.educore.educore_api.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.StudentFeeAssignmentRequest;
import com.educore.educore_api.dto.StudentFeeAssignmentResponse;
import com.educore.educore_api.entity.*;
import com.educore.educore_api.enums.*;
import com.educore.educore_api.repository.*;

@Service
public class StudentFeeAssignmentService {

        private final StudentFeeAssignmentRepository repository;
        private final FeePaymentRepository paymentRepository;
        private final StudentEnrollmentRepository enrollmentRepository;
        private final FeeStructureRepository feeStructureRepository;
        private final SchoolRepository schoolRepository;
        private final SchoolMembershipRepository membershipRepository;

        public StudentFeeAssignmentService(
                        StudentFeeAssignmentRepository repository,
                        StudentEnrollmentRepository enrollmentRepository,
                        FeeStructureRepository feeStructureRepository,
                        SchoolRepository schoolRepository,
                        SchoolMembershipRepository membershipRepository,
                        FeePaymentRepository paymentRepository) {

                this.repository = repository;
                this.enrollmentRepository = enrollmentRepository;
                this.feeStructureRepository = feeStructureRepository;
                this.schoolRepository = schoolRepository;
                this.membershipRepository = membershipRepository;
                this.paymentRepository = paymentRepository;
        }

        @Transactional
        public StudentFeeAssignmentResponse create(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin,
                        StudentFeeAssignmentRequest request) {

                getSchool(schoolId);
                authorize(schoolId, requesterId, platformAdmin);

                StudentEnrollment enrollment = getEnrollment(
                                request.enrollmentId(), schoolId);

                FeeStructure fee = feeStructureRepository
                                .findByIdAndSchool_Id(request.feeStructureId(), schoolId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Fee structure not found."));

                validateEnrollmentAndFee(enrollment, fee);

                if (repository.existsByEnrollment_IdAndFeeStructure_Id(
                                enrollment.getId(), fee.getId())) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "This fee has already been assigned to the student.");
                }

                DiscountCalculation calculation = calculateDiscount(fee.getAmount(), request);

                StudentFeeAssignment assignment = new StudentFeeAssignment(
                                enrollment,
                                fee,
                                fee.getAmount(),
                                calculation.type(),
                                calculation.value(),
                                calculation.discountAmount(),
                                calculation.amountDue(),
                                request.waived(),
                                calculation.waiverReason());

                return new StudentFeeAssignmentResponse(repository.save(assignment));
        }

        @Transactional(readOnly = true)
        public List<StudentFeeAssignmentResponse> getAll(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin) {

                getSchool(schoolId);
                authorize(schoolId, requesterId, platformAdmin);

                return repository
                                .findAllByEnrollment_Student_School_IdOrderByCreatedAtDesc(schoolId)
                                .stream()
                                .map(StudentFeeAssignmentResponse::new)
                                .toList();
        }

        @Transactional(readOnly = true)
        public Page<StudentFeeAssignmentResponse> getAllPage(
                        Long schoolId, Long requesterId, boolean platformAdmin,
                        Pageable pageable) {

                getSchool(schoolId);
                authorize(schoolId, requesterId, platformAdmin);

                return repository.findAllByEnrollment_Student_School_Id(
                                schoolId, assignmentPageable(pageable))
                                .map(StudentFeeAssignmentResponse::new);
        }

        @Transactional(readOnly = true)
        public Page<StudentFeeAssignmentResponse> getByStudentPage(
                        Long schoolId, Long studentId, Long requesterId,
                        boolean platformAdmin, Pageable pageable) {

                getSchool(schoolId);
                authorize(schoolId, requesterId, platformAdmin);

                boolean enrolledInSchool = enrollmentRepository
                                .findAllByStudent_IdOrderByEnrolledAtDesc(studentId)
                                .stream()
                                .anyMatch(e -> e.getStudent().getSchool().getId().equals(schoolId));

                if (!enrolledInSchool) {
                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Student not found in this school.");
                }

                return repository.findAllByEnrollment_Student_IdAndEnrollment_Student_School_Id(
                                studentId, schoolId, assignmentPageable(pageable))
                                .map(StudentFeeAssignmentResponse::new);
        }

        private Pageable assignmentPageable(Pageable pageable) {
                return PageRequest.of(
                                pageable.getPageNumber(),
                                Math.min(pageable.getPageSize(), 100),
                                Sort.by(Sort.Direction.DESC, "createdAt")
                                                .and(Sort.by(Sort.Direction.DESC, "id")));
        }

        @Transactional(readOnly = true)
        public List<StudentFeeAssignmentResponse> getByStudent(
                        Long schoolId,
                        Long studentId,
                        Long requesterId,
                        boolean platformAdmin) {

                getSchool(schoolId);
                authorize(schoolId, requesterId, platformAdmin);

                // Confirm that the student belongs to this school.
                boolean studentExists = repository
                                .findAllByEnrollment_Student_IdOrderByCreatedAtDesc(studentId)
                                .stream()
                                .anyMatch(a -> a.getEnrollment().getStudent()
                                                .getSchool().getId().equals(schoolId));

                if (!studentExists) {
                        // A student may exist without any fee assignments.
                        // Verify ownership through their enrollment records below.
                        boolean enrolledInSchool = enrollmentRepository
                                        .findAllByStudent_IdOrderByEnrolledAtDesc(studentId)
                                        .stream()
                                        .anyMatch(e -> e.getStudent().getSchool().getId()
                                                        .equals(schoolId));

                        if (!enrolledInSchool) {
                                throw new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Student not found in this school.");
                        }
                }

                return repository
                                .findAllByEnrollment_Student_IdOrderByCreatedAtDesc(studentId)
                                .stream()
                                .filter(a -> a.getEnrollment().getStudent().getSchool()
                                                .getId().equals(schoolId))
                                .map(StudentFeeAssignmentResponse::new)
                                .toList();
        }

        @Transactional
        public StudentFeeAssignmentResponse update(
                        Long schoolId,
                        Long assignmentId,
                        Long requesterId,
                        boolean platformAdmin,
                        StudentFeeAssignmentRequest request) {

                getSchool(schoolId);
                authorize(schoolId, requesterId, platformAdmin);
                StudentFeeAssignment assignment = getAssignmentForUpdate(
                                assignmentId, schoolId);

                if (paymentRepository.existsByFeeAssignment_Id(assignmentId)) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "A fee assignment with payment history cannot be modified.");
                }
                // StudentFeeAssignment assignment = repository
                // .findByIdAndEnrollment_Student_School_Id(
                // assignmentId, schoolId)
                // .orElseThrow(() -> new ResponseStatusException(
                // HttpStatus.NOT_FOUND, "Fee assignment not found."));

                // if (!assignment.getEnrollment().getId().equals(request.enrollmentId())
                // || !assignment.getFeeStructure().getId()
                // .equals(request.feeStructureId())) {
                // throw new ResponseStatusException(
                // HttpStatus.BAD_REQUEST,
                // "An assignment cannot be moved to another enrollment or fee structure.");
                // }

                DiscountCalculation calculation = calculateDiscount(
                                assignment.getFeeAmount(), request);

                assignment.updateDiscount(
                                calculation.type(),
                                calculation.value(),
                                calculation.discountAmount(),
                                calculation.amountDue(),
                                request.waived(),
                                calculation.waiverReason());

                return new StudentFeeAssignmentResponse(repository.save(assignment));
        }

        @Transactional
        public void delete(
                        Long schoolId,
                        Long assignmentId,
                        Long requesterId,
                        boolean platformAdmin) {

                getSchool(schoolId);
                authorize(schoolId, requesterId, platformAdmin);

                StudentFeeAssignment assignment = getAssignmentForUpdate(
                                assignmentId, schoolId);

                if (paymentRepository.existsByFeeAssignment_Id(assignmentId)) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "A fee assignment with payment history cannot be deleted.");
                }

                repository.delete(assignment);
        }

        private StudentEnrollment getEnrollment(Long enrollmentId, Long schoolId) {
                StudentEnrollment enrollment = enrollmentRepository.findById(enrollmentId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Student enrollment not found."));

                if (!enrollment.getStudent().getSchool().getId().equals(schoolId)) {
                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Student enrollment not found in this school.");
                }

                if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Fees can only be assigned to an active student enrollment.");
                }

                return enrollment;
        }

        private StudentFeeAssignment getAssignmentForUpdate(
                        Long assignmentId,
                        Long schoolId) {

                StudentFeeAssignment assignment = repository
                                .findByIdForUpdate(assignmentId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Fee assignment not found."));

                if (!assignment.getEnrollment().getStudent()
                                .getSchool().getId().equals(schoolId)) {
                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Fee assignment not found.");
                }

                return assignment;
        }

        private void validateEnrollmentAndFee(
                        StudentEnrollment enrollment,
                        FeeStructure fee) {

                if (!enrollment.getSchoolClass().getId()
                                .equals(fee.getSchoolClass().getId())
                                || !enrollment.getAcademicYear().getId()
                                                .equals(fee.getAcademicYear().getId())) {

                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "The fee structure must match the student's class and academic year.");
                }
        }

        private DiscountCalculation calculateDiscount(
                        BigDecimal feeAmount,
                        StudentFeeAssignmentRequest request) {

                BigDecimal value = request.discountValue();
                DiscountType type = request.discountType();
                String reason = request.waiverReason();

                if (request.waived()) {
                        if (reason == null || reason.isBlank()) {
                                throw new ResponseStatusException(
                                                HttpStatus.BAD_REQUEST,
                                                "A reason is required when waiving a fee.");
                        }

                        if (type != DiscountType.NONE || value.compareTo(BigDecimal.ZERO) != 0) {
                                throw new ResponseStatusException(
                                                HttpStatus.BAD_REQUEST,
                                                "A waived fee cannot also have a discount.");
                        }

                        return new DiscountCalculation(
                                        DiscountType.NONE,
                                        BigDecimal.ZERO,
                                        feeAmount,
                                        BigDecimal.ZERO,
                                        reason.trim());
                }

                if (reason != null && !reason.isBlank()) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "A waiver reason can only be provided for a waived fee.");
                }

                BigDecimal discountAmount;

                switch (type) {
                        case NONE -> {
                                if (value.compareTo(BigDecimal.ZERO) != 0) {
                                        throw new ResponseStatusException(
                                                        HttpStatus.BAD_REQUEST,
                                                        "A NONE discount must have a value of zero.");
                                }
                                discountAmount = BigDecimal.ZERO;
                        }
                        case FIXED -> {
                                if (value.compareTo(feeAmount) > 0) {
                                        throw new ResponseStatusException(
                                                        HttpStatus.BAD_REQUEST,
                                                        "The fixed discount cannot exceed the fee amount.");
                                }
                                discountAmount = value.setScale(2, RoundingMode.HALF_UP);
                        }
                        case PERCENTAGE -> {
                                if (value.compareTo(new BigDecimal("100")) > 0) {
                                        throw new ResponseStatusException(
                                                        HttpStatus.BAD_REQUEST,
                                                        "A percentage discount cannot exceed 100%.");
                                }
                                discountAmount = feeAmount.multiply(value)
                                                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                        }
                        default -> throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST, "Invalid discount type.");
                }

                BigDecimal amountDue = feeAmount.subtract(discountAmount)
                                .setScale(2, RoundingMode.HALF_UP);

                return new DiscountCalculation(
                                type,
                                value,
                                discountAmount,
                                amountDue,
                                null);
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

                if (platformAdmin)
                        return;

                SchoolMembership membership = membershipRepository
                                .findByUser_IdAndSchool_Id(requesterId, schoolId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.FORBIDDEN, "You do not belong to this school."));

                if (membership.getStatus() != MembershipStatus.ACTIVE
                                || membership.getRole() != SchoolRole.SCHOOL_ADMIN) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Only active school administrators can manage fee assignments.");
                }
        }

        private record DiscountCalculation(
                        DiscountType type,
                        BigDecimal value,
                        BigDecimal discountAmount,
                        BigDecimal amountDue,
                        String waiverReason) {
        }
}
