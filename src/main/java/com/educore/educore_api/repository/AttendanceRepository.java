
package com.educore.educore_api.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.AttendanceRecord;

public interface AttendanceRepository
        extends JpaRepository<AttendanceRecord, Long> {

    List<AttendanceRecord> findAllByStudentEnrollment_SchoolClass_IdAndAttendanceDateOrderByStudentEnrollment_Student_AdmissionNumberAsc(
            Long classId, LocalDate attendanceDate);

    Page<AttendanceRecord> findAllByStudentEnrollment_SchoolClass_IdAndAttendanceDate(
            Long classId, LocalDate attendanceDate, Pageable pageable);

    boolean existsByStudentEnrollment_IdAndAttendanceDate(
            Long enrollmentId, LocalDate attendanceDate);

    Optional<AttendanceRecord> findByIdAndStudentEnrollment_SchoolClass_IdAndStudentEnrollment_SchoolClass_School_Id(
            Long id, Long classId, Long schoolId);

    List<AttendanceRecord> findAllByStudentEnrollment_SchoolClass_School_IdAndAttendanceDateBetween(
            Long schoolId, LocalDate from, LocalDate to);

    List<AttendanceRecord> findAllByStudentEnrollment_Student_IdAndStudentEnrollment_SchoolClass_School_IdOrderByAttendanceDateDesc(
            Long studentId, Long schoolId);

    Page<AttendanceRecord> findAllByStudentEnrollment_Student_IdAndStudentEnrollment_SchoolClass_School_Id(
            Long studentId, Long schoolId, Pageable pageable);
}
