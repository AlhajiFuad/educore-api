
package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import com.educore.educore_api.entity.Assessment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface AssessmentRepository
                extends JpaRepository<Assessment, Long> {

        List<Assessment> findAllByClassSubject_IdOrderByAssessmentDateDesc(
                        Long classSubjectId);

        Optional<Assessment> findByIdAndClassSubject_Id(
                        Long id, Long classSubjectId);

        List<Assessment> findAllByClassSubject_SchoolClass_IdOrderByAssessmentDateDesc(
                        Long classId);

        Optional<Assessment> findByIdAndClassSubject_SchoolClass_Id(
                        Long assessmentId,
                        Long classId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                SELECT assessment
                FROM Assessment assessment
                WHERE assessment.id = :assessmentId
                  AND assessment.classSubject.schoolClass.id = :classId
                """)
        Optional<Assessment> findByIdAndClassSubject_SchoolClass_IdForUpdate(
                        @Param("assessmentId") Long assessmentId,
                        @Param("classId") Long classId);

        Page<Assessment> findAllByClassSubject_SchoolClass_Id(
                        Long classId, Pageable pageable);

boolean existsByClassSubject_Id(Long classSubjectId);
}
