package com.educore.educore_api.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.educore.educore_api.entity.FeePayment;

import jakarta.persistence.LockModeType;

public interface FeePaymentRepository
                extends JpaRepository<FeePayment, Long> {

        @Query("""
                            SELECT COALESCE(SUM(p.amount), 0)
                            FROM FeePayment p
                            WHERE p.feeAssignment.id = :assignmentId
                              AND p.status = com.educore.educore_api.enums.PaymentStatus.COMPLETED
                        """)
        BigDecimal sumCompletedPayments(
                        @Param("assignmentId") Long assignmentId);

        List<FeePayment> findAllBySchoolIdOrderByPaymentDateDescCreatedAtDesc(
                        Long schoolId);

        Page<FeePayment> findAllBySchoolId(Long schoolId, Pageable pageable);

        List<FeePayment> findAllByFeeAssignment_IdAndSchoolIdOrderByPaymentDateDescCreatedAtDesc(
                        Long assignmentId, Long schoolId);

        Page<FeePayment> findAllByFeeAssignment_IdAndSchoolId(
                        Long assignmentId, Long schoolId, Pageable pageable);

        List<FeePayment> findAllByFeeAssignment_Enrollment_Student_IdAndSchoolIdOrderByPaymentDateDescCreatedAtDesc(
                        Long studentId, Long schoolId);

        Page<FeePayment> findAllByFeeAssignment_Enrollment_Student_IdAndSchoolId(
                        Long studentId, Long schoolId, Pageable pageable);

        Optional<FeePayment> findByIdAndSchoolId(Long id, Long schoolId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                            SELECT p FROM FeePayment p
                            WHERE p.id = :paymentId
                              AND p.schoolId = :schoolId
                        """)
        Optional<FeePayment> findByIdAndSchoolIdForUpdate(
                        @Param("paymentId") Long paymentId,
                        @Param("schoolId") Long schoolId);

        boolean existsByFeeAssignment_IdAndStatus(
                        Long assignmentId,
                        com.educore.educore_api.enums.PaymentStatus status);

        boolean existsByFeeAssignment_Id(Long assignmentId);
}