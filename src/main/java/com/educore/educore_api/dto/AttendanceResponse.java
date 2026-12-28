
package com.educore.educore_api.dto;

import java.time.LocalDate;

import com.educore.educore_api.entity.AttendanceRecord;
import com.educore.educore_api.enums.AttendanceStatus;

public record AttendanceResponse(
    Long id,
    Long enrollmentId,
    Long studentId,
    String admissionNumber,
    String studentName,
    Long classId,
    String className,
    LocalDate attendanceDate,
    AttendanceStatus status
) {
    public AttendanceResponse(AttendanceRecord record) {
        this(
            record.getId(),
            record.getStudentEnrollment().getId(),
            record.getStudentEnrollment().getStudent().getId(),
            record.getStudentEnrollment().getStudent().getAdmissionNumber(),
            record.getStudentEnrollment().getStudent()
                .getMembership().getUser().getFullName(),
            record.getStudentEnrollment().getSchoolClass().getId(),
            record.getStudentEnrollment().getSchoolClass().getName(),
            record.getAttendanceDate(),
            record.getStatus()
        );
    }
}
