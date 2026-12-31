
package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.AssessmentScore;

public interface AssessmentScoreRepository
        extends JpaRepository<AssessmentScore, Long> {

    List<AssessmentScore> findAllByAssessment_IdOrderByStudentEnrollment_Student_AdmissionNumberAsc(
            Long assessmentId);

    List<AssessmentScore> findAllByStudentEnrollment_IdOrderByAssessment_AssessmentDateDesc(
            Long enrollmentId);

    List<AssessmentScore> findAllByAssessment_ClassSubject_SchoolClass_School_IdAndAssessment_AssessmentDateBetween(
            Long schoolId,
            java.time.LocalDate from,
            java.time.LocalDate to);

    Optional<AssessmentScore> findByIdAndAssessment_Id(
            Long id, Long assessmentId);

    Optional<AssessmentScore> findByAssessment_IdAndStudentEnrollment_Id(
            Long assessmentId, Long enrollmentId);

    boolean existsByAssessment_IdAndStudentEnrollment_Id(
            Long assessmentId, Long enrollmentId);
}
