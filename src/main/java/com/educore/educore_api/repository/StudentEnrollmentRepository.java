package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.StudentEnrollment;
import com.educore.educore_api.enums.EnrollmentStatus;

public interface StudentEnrollmentRepository
        extends JpaRepository<StudentEnrollment, Long> {

    boolean existsByStudent_Id(Long studentId);

    boolean existsByStudent_IdAndAcademicYear_IdAndStatus(
            Long studentId, Long academicYearId, EnrollmentStatus status);

    List<StudentEnrollment> findAllByStudent_IdOrderByEnrolledAtDesc(Long studentId);

    Page<StudentEnrollment> findAllByStudent_IdAndStudent_School_Id(
            Long studentId, Long schoolId, Pageable pageable);

    Optional<StudentEnrollment> findByIdAndStudent_Id(Long id, Long studentId);

    Optional<StudentEnrollment> findByIdAndSchoolClass_Id(
            Long id, Long classId);

    List<StudentEnrollment> findAllBySchoolClass_School_IdAndAcademicYear_Id(
            Long schoolId, Long academicYearId);

    List<StudentEnrollment>
    findAllBySchoolClass_IdAndAcademicYear_IdAndStatusOrderByStudent_AdmissionNumberAsc(
            Long classId,
            Long academicYearId,
            EnrollmentStatus status);

boolean existsByAcademicYear_Id(Long academicYearId);

boolean existsBySchoolClass_Id(Long classId);
}
