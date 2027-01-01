package com.educore.educore_api.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.StudentReportCard;
import com.educore.educore_api.enums.ReportCardStatus;

public interface StudentReportCardRepository
        extends JpaRepository<StudentReportCard, Long> {

    Optional<StudentReportCard> findByStudentEnrollment_IdAndAcademicTerm_Id(
            Long enrollmentId, Long termId);

    List<StudentReportCard>
    findAllByStudentEnrollment_SchoolClass_IdAndAcademicTerm_IdOrderByStudentEnrollment_Student_AdmissionNumberAsc(
            Long classId, Long termId);

    Page<StudentReportCard>
    findAllByStudentEnrollment_SchoolClass_IdAndAcademicTerm_Id(
            Long classId, Long termId, Pageable pageable);

    Optional<StudentReportCard> findByIdAndSchool_Id(Long id, Long schoolId);

    List<StudentReportCard>
    findAllByStudentEnrollment_Student_IdAndSchool_IdAndStatusOrderByAcademicTerm_StartDateDesc(
            Long studentId, Long schoolId, ReportCardStatus status);

    Page<StudentReportCard>
    findAllByStudentEnrollment_Student_IdAndSchool_IdAndStatus(
            Long studentId, Long schoolId, ReportCardStatus status,
            Pageable pageable);

    Optional<StudentReportCard>
    findByIdAndStudentEnrollment_Student_IdAndSchool_IdAndStatus(
            Long id, Long studentId, Long schoolId, ReportCardStatus status);

boolean existsByAcademicTerm_Id(Long academicTermId);
}
