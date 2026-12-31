package com.educore.educore_api.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.temporal.ChronoUnit;
import com.educore.educore_api.dto.*;
import com.educore.educore_api.entity.*;
import com.educore.educore_api.enums.*;
import com.educore.educore_api.repository.*;

@Service
public class FinancialReportService {

        private static final BigDecimal ZERO = BigDecimal.ZERO;
        private static final String CURRENCY = "GHS";

        private final StudentFeeAssignmentRepository assignmentRepository;
        private final FeePaymentRepository paymentRepository;
        private final SchoolRepository schoolRepository;
        private final SchoolMembershipRepository membershipRepository;

        public FinancialReportService(
                        StudentFeeAssignmentRepository assignmentRepository,
                        FeePaymentRepository paymentRepository,
                        SchoolRepository schoolRepository,
                        SchoolMembershipRepository membershipRepository) {

                this.assignmentRepository = assignmentRepository;
                this.paymentRepository = paymentRepository;
                this.schoolRepository = schoolRepository;
                this.membershipRepository = membershipRepository;
        }

        @Transactional(readOnly = true)
        public FinancialReportSummaryResponse getSummary(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin,
                        Long academicYearId,
                        Long classId,
                        LocalDate from,
                        LocalDate to) {

                validateDates(from, to);
                authorize(schoolId, requesterId, platformAdmin);

                List<StudentFeeAssignment> assignments = getAssignments(schoolId, academicYearId, classId);

                List<FeePayment> payments = getPayments(schoolId, assignments);

                BigDecimal originalFees = ZERO;
                BigDecimal discounts = ZERO;
                BigDecimal amountDue = ZERO;
                BigDecimal collectedInPeriod = ZERO;
                BigDecimal outstanding = ZERO;
                long waivedCount = 0;

                Map<Long, BigDecimal> allTimePayments = calculateCompletedPayments(payments, null, null);

                Map<Long, BigDecimal> periodPayments = calculateCompletedPayments(payments, from, to);

                for (StudentFeeAssignment assignment : assignments) {

                        originalFees = originalFees.add(assignment.getFeeAmount());

                        discounts = discounts.add(assignment.getDiscountAmount());

                        amountDue = amountDue.add(assignment.getAmountDue());

                        if (assignment.isWaived()) {
                                waivedCount++;
                        }

                        Long assignmentId = assignment.getId();

                        BigDecimal totalPaid = allTimePayments.getOrDefault(
                                        assignmentId, ZERO);

                        BigDecimal periodPaid = periodPayments.getOrDefault(
                                        assignmentId, ZERO);

                        outstanding = outstanding.add(
                                        assignment.getAmountDue().subtract(totalPaid));

                        collectedInPeriod = collectedInPeriod.add(periodPaid);
                }

                return new FinancialReportSummaryResponse(
                                assignments.size(),
                                waivedCount,
                                originalFees,
                                discounts,
                                amountDue,
                                collectedInPeriod,
                                outstanding,
                                CURRENCY);
        }

        @Transactional(readOnly = true)
        public List<PaymentMethodSummaryResponse> getPaymentMethodSummary(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin,
                        Long academicYearId,
                        Long classId,
                        LocalDate from,
                        LocalDate to) {

                validateDates(from, to);
                authorize(schoolId, requesterId, platformAdmin);

                List<StudentFeeAssignment> assignments = getAssignments(schoolId, academicYearId, classId);

                Set<Long> assignmentIds = assignments.stream()
                                .map(StudentFeeAssignment::getId)
                                .collect(Collectors.toSet());

                Map<PaymentMethod, List<FeePayment>> grouped = getPayments(schoolId, assignments).stream()
                                .filter(p -> p.getStatus() == PaymentStatus.COMPLETED)
                                .filter(p -> assignmentIds.contains(
                                                p.getFeeAssignment().getId()))
                                .filter(p -> isWithinDateRange(
                                                p.getPaymentDate(), from, to))
                                .collect(Collectors.groupingBy(
                                                FeePayment::getPaymentMethod));

                return Arrays.stream(PaymentMethod.values())
                                .map(method -> {
                                        List<FeePayment> methodPayments = grouped.getOrDefault(method, List.of());

                                        BigDecimal total = methodPayments.stream()
                                                        .map(FeePayment::getAmount)
                                                        .reduce(ZERO, BigDecimal::add);

                                        return new PaymentMethodSummaryResponse(
                                                        method,
                                                        methodPayments.size(),
                                                        total,
                                                        CURRENCY);
                                })
                                .filter(item -> item.transactionCount() > 0)
                                .toList();
        }

        @Transactional(readOnly = true)
        public List<ClassFeeSummaryResponse> getClassSummary(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin,
                        Long academicYearId,
                        LocalDate from,
                        LocalDate to) {

                validateDates(from, to);
                authorize(schoolId, requesterId, platformAdmin);

                List<StudentFeeAssignment> assignments = getAssignments(schoolId, academicYearId, null);

                List<FeePayment> payments = getPayments(schoolId, assignments);

                Map<Long, BigDecimal> allTimePayments = calculateCompletedPayments(payments, null, null);

                Map<Long, BigDecimal> periodPayments = calculateCompletedPayments(payments, from, to);

                Map<Long, List<StudentFeeAssignment>> grouped = assignments.stream().collect(Collectors.groupingBy(
                                a -> a.getEnrollment().getSchoolClass().getId()));

                List<ClassFeeSummaryResponse> results = new ArrayList<>();

                for (List<StudentFeeAssignment> classAssignments : grouped.values()) {

                        StudentFeeAssignment first = classAssignments.get(0);

                        SchoolClass schoolClass = first.getEnrollment().getSchoolClass();

                        AcademicYear academicYear = first.getEnrollment().getAcademicYear();

                        BigDecimal amountDue = ZERO;
                        BigDecimal collected = ZERO;
                        BigDecimal outstanding = ZERO;
                        long waivedCount = 0;

                        for (StudentFeeAssignment assignment : classAssignments) {

                                Long id = assignment.getId();

                                amountDue = amountDue.add(assignment.getAmountDue());

                                collected = collected.add(
                                                periodPayments.getOrDefault(id, ZERO));

                                outstanding = outstanding.add(
                                                assignment.getAmountDue().subtract(
                                                                allTimePayments.getOrDefault(id, ZERO)));

                                if (assignment.isWaived()) {
                                        waivedCount++;
                                }
                        }

                        results.add(new ClassFeeSummaryResponse(
                                        schoolClass.getId(),
                                        schoolClass.getName(),
                                        academicYear.getId(),
                                        academicYear.getName(),
                                        classAssignments.size(),
                                        amountDue,
                                        collected,
                                        outstanding,
                                        waivedCount,
                                        CURRENCY));
                }

                return results.stream()
                                .sorted(Comparator.comparing(
                                                ClassFeeSummaryResponse::className))
                                .toList();
        }

        @Transactional(readOnly = true)
        public List<StudentOutstandingResponse> getStudentOutstandingBalances(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin,
                        Long academicYearId,
                        Long classId) {

                authorize(schoolId, requesterId, platformAdmin);

                List<StudentFeeAssignment> assignments = getAssignments(schoolId, academicYearId, classId);

                List<FeePayment> payments = getPayments(schoolId, assignments);

                Map<Long, BigDecimal> allTimePayments = calculateCompletedPayments(payments, null, null);

                Map<Long, List<StudentFeeAssignment>> grouped = assignments.stream().collect(Collectors.groupingBy(
                                a -> a.getEnrollment().getStudent().getId()));

                List<StudentOutstandingResponse> results = new ArrayList<>();

                for (List<StudentFeeAssignment> studentAssignments : grouped.values()) {

                        StudentProfile student = studentAssignments.get(0)
                                        .getEnrollment().getStudent();

                        BigDecimal amountDue = ZERO;
                        BigDecimal totalPaid = ZERO;

                        for (StudentFeeAssignment assignment : studentAssignments) {

                                amountDue = amountDue.add(assignment.getAmountDue());

                                totalPaid = totalPaid.add(
                                                allTimePayments.getOrDefault(
                                                                assignment.getId(), ZERO));
                        }

                        BigDecimal outstanding = amountDue.subtract(totalPaid);

                        if (outstanding.signum() > 0) {
                                results.add(new StudentOutstandingResponse(
                                                student.getId(),
                                                student.getAdmissionNumber(),
                                                amountDue,
                                                totalPaid,
                                                outstanding,
                                                CURRENCY));
                        }
                }

                return results.stream()
                                .sorted(Comparator.comparing(
                                                StudentOutstandingResponse::outstandingBalance)
                                                .reversed())
                                .toList();
        }

        @Transactional(readOnly = true)
        public List<OverdueFeeResponse> getOverdueFees(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin,
                        Long academicYearId,
                        Long classId,
                        LocalDate asOf) {

                authorize(schoolId, requesterId, platformAdmin);

                LocalDate reportDate = asOf == null ? LocalDate.now() : asOf;

                List<StudentFeeAssignment> assignments = getAssignments(schoolId, academicYearId, classId);

                List<FeePayment> payments = getPayments(schoolId, assignments);

                Map<Long, BigDecimal> allTimePayments = calculateCompletedPayments(payments, null, null);

                return assignments.stream()
                                .filter(assignment -> !assignment.isWaived())
                                .filter(assignment -> assignment.getFeeStructure().getDueDate() != null)
                                .filter(assignment -> assignment.getFeeStructure()
                                                .getDueDate().isBefore(reportDate))
                                .filter(assignment -> {
                                        BigDecimal paid = allTimePayments.getOrDefault(
                                                        assignment.getId(), ZERO);

                                        return assignment.getAmountDue()
                                                        .subtract(paid).signum() > 0;
                                })
                                .map(assignment -> new OverdueFeeResponse(
                                                assignment,
                                                allTimePayments.getOrDefault(
                                                                assignment.getId(), ZERO),
                                                reportDate))
                                .sorted(Comparator
                                                .comparing(OverdueFeeResponse::daysOverdue)
                                                .reversed())
                                .toList();
        }

        @Transactional(readOnly = true)
        public Page<ClassFeeSummaryResponse> getClassSummaryPage(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin,
                        Long academicYearId,
                        LocalDate from,
                        LocalDate to,
                        Pageable pageable) {

                Pageable safePageable = safePageable(pageable);

                List<ClassFeeSummaryResponse> results = getClassSummary(
                                schoolId, requesterId, platformAdmin,
                                academicYearId, from, to);

                return toPage(results, safePageable);
        }

        @Transactional(readOnly = true)
        public Page<StudentOutstandingResponse> getStudentOutstandingBalancesPage(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin,
                        Long academicYearId,
                        Long classId,
                        Pageable pageable) {

                Pageable safePageable = safePageable(pageable);

                // Aggregate every assignment for each student before pagination.
                List<StudentOutstandingResponse> results =
                                getStudentOutstandingBalances(
                                                schoolId, requesterId, platformAdmin,
                                                academicYearId, classId);

                return toPage(results, safePageable);
        }

        @Transactional(readOnly = true)
        public Page<OverdueFeeResponse> getOverdueFeesPage(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin,
                        Long academicYearId,
                        Long classId,
                        LocalDate asOf,
                        Pageable pageable) {

                Pageable safePageable = safePageable(pageable);

                // Filter waived and fully paid assignments before pagination.
                List<OverdueFeeResponse> results = getOverdueFees(
                                schoolId, requesterId, platformAdmin,
                                academicYearId, classId, asOf);

                return toPage(results, safePageable);
        }

        private Pageable safePageable(Pageable pageable) {
                return PageRequest.of(
                                pageable.getPageNumber(),
                                Math.min(pageable.getPageSize(), 100),
                                Sort.unsorted());
        }

        private <T> Page<T> toPage(List<T> results, Pageable pageable) {
                int start = (int) pageable.getOffset();

                if (start >= results.size()) {
                        return new PageImpl<>(List.of(), pageable, results.size());
                }

                int end = Math.min(start + pageable.getPageSize(), results.size());

                return new PageImpl<>(
                                results.subList(start, end),
                                pageable,
                                results.size());
        }

        private List<StudentFeeAssignment> getAssignments(
                        Long schoolId,
                        Long academicYearId,
                        Long classId) {

                return assignmentRepository
                                .findAllByEnrollment_Student_School_IdOrderByCreatedAtDesc(
                                                schoolId)
                                .stream()
                                .filter(a -> academicYearId == null
                                                || a.getEnrollment().getAcademicYear()
                                                                .getId().equals(academicYearId))
                                .filter(a -> classId == null
                                                || a.getEnrollment().getSchoolClass()
                                                                .getId().equals(classId))
                                .toList();
        }

        private List<FeePayment> getPayments(
                        Long schoolId,
                        List<StudentFeeAssignment> assignments) {

                Set<Long> assignmentIds = assignments.stream()
                                .map(StudentFeeAssignment::getId)
                                .collect(Collectors.toSet());

                return paymentRepository
                                .findAllBySchoolIdOrderByPaymentDateDescCreatedAtDesc(
                                                schoolId)
                                .stream()
                                .filter(p -> assignmentIds.contains(
                                                p.getFeeAssignment().getId()))
                                .toList();
        }

        private Map<Long, BigDecimal> calculateCompletedPayments(
                        List<FeePayment> payments,
                        LocalDate from,
                        LocalDate to) {

                return payments.stream()
                                .filter(p -> p.getStatus() == PaymentStatus.COMPLETED)
                                .filter(p -> isWithinDateRange(
                                                p.getPaymentDate(), from, to))
                                .collect(Collectors.groupingBy(
                                                p -> p.getFeeAssignment().getId(),
                                                Collectors.mapping(
                                                                FeePayment::getAmount,
                                                                Collectors.reducing(ZERO, BigDecimal::add))));
        }

        private boolean isWithinDateRange(
                        LocalDate date,
                        LocalDate from,
                        LocalDate to) {

                return (from == null || !date.isBefore(from))
                                && (to == null || !date.isAfter(to));
        }

        private void validateDates(LocalDate from, LocalDate to) {
                if (from != null && to != null && from.isAfter(to)) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "The start date cannot be after the end date.");
                }
        }

        private void authorize(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin) {

                School school = schoolRepository.findById(schoolId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "School not found."));

                if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT, "This school is not active.");
                }

                if (platformAdmin)
                        return;

                SchoolMembership membership = membershipRepository
                                .findByUser_IdAndSchool_Id(requesterId, schoolId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.FORBIDDEN,
                                                "You do not belong to this school."));

                if (membership.getStatus() != MembershipStatus.ACTIVE
                                || membership.getRole() != SchoolRole.SCHOOL_ADMIN) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Only active school administrators can view financial reports.");
                }
        }
}