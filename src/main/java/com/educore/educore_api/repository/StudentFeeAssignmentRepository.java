
package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import com.educore.educore_api.entity.StudentFeeAssignment;

public interface StudentFeeAssignmentRepository
                extends JpaRepository<StudentFeeAssignment, Long> {

        List<StudentFeeAssignment> findAllByEnrollment_Student_School_IdOrderByCreatedAtDesc(Long schoolId);

        Page<StudentFeeAssignment> findAllByEnrollment_Student_School_Id(
                        Long schoolId, Pageable pageable);

        List<StudentFeeAssignment> findAllByEnrollment_Student_IdOrderByCreatedAtDesc(Long studentId);

        Page<StudentFeeAssignment> findAllByEnrollment_Student_IdAndEnrollment_Student_School_Id(
                        Long studentId, Long schoolId, Pageable pageable);

        Optional<StudentFeeAssignment> findByIdAndEnrollment_Student_School_Id(Long id, Long schoolId);

        boolean existsByEnrollment_IdAndFeeStructure_Id(
                        Long enrollmentId, Long feeStructureId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                            SELECT a FROM StudentFeeAssignment a
                            WHERE a.id = :assignmentId
                        """)
        Optional<StudentFeeAssignment> findByIdForUpdate(
                        @Param("assignmentId") Long assignmentId);
}
