package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.StudentEnrollment;
import com.educore.educore_api.enums.EnrollmentStatus;

public interface StudentEnrollmentRepository
                extends JpaRepository<StudentEnrollment, Long> {

        boolean existsByStudent_IdAndAcademicYear_IdAndStatus(
                        Long studentId, Long academicYearId, EnrollmentStatus status);

        List<StudentEnrollment> findAllByStudent_IdOrderByEnrolledAtDesc(Long studentId);

        Optional<StudentEnrollment> findByIdAndStudent_Id(Long id, Long studentId);

        Optional<StudentEnrollment> findByIdAndSchoolClass_Id(
                        Long id, Long classId);

        List<StudentEnrollment> findAllBySchoolClass_School_IdAndAcademicYear_Id(
                Long schoolId, Long academicYearId);

        List<StudentEnrollment>
        findAllBySchoolClass_IdAndAcademicYear_IdAndStatusOrderByStudent_AdmissionNumberAsc(
                Long classId,
                Long academicYearId,
                com.educore.educore_api.enums.EnrollmentStatus status);
}
