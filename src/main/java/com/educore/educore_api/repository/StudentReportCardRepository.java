package com.educore.educore_api.repository;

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

    Optional<StudentReportCard> findByIdAndSchool_Id(Long id, Long schoolId);

    List<StudentReportCard>
    findAllByStudentEnrollment_Student_IdAndSchool_IdAndStatusOrderByAcademicTerm_StartDateDesc(
            Long studentId, Long schoolId, ReportCardStatus status);

    Optional<StudentReportCard>
    findByIdAndStudentEnrollment_Student_IdAndSchool_IdAndStatus(
            Long id, Long studentId, Long schoolId, ReportCardStatus status);
}
