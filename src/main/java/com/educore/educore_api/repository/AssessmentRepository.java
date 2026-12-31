
package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import com.educore.educore_api.entity.Assessment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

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

        Page<Assessment> findAllByClassSubject_SchoolClass_Id(
                        Long classId, Pageable pageable);
}
