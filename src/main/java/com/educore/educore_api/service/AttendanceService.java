
package com.educore.educore_api.service;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.entity.*;
import com.educore.educore_api.enums.*;
import com.educore.educore_api.repository.*;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final SchoolRepository schoolRepository;
    private final SchoolClassRepository classRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            StudentEnrollmentRepository enrollmentRepository,
            SchoolMembershipRepository membershipRepository,
            SchoolRepository schoolRepository,
            SchoolClassRepository classRepository,
            UserRepository userRepository,
            NotificationService notificationService) {
        this.attendanceRepository = attendanceRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.membershipRepository = membershipRepository;
        this.schoolRepository = schoolRepository;
        this.classRepository = classRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public List<AttendanceResponse> recordAttendance(
            Long schoolId,
            Long classId,
            Long requesterId,
            boolean platformAdmin,
            BulkAttendanceRequest request) {

        getActiveSchool(schoolId);
        SchoolClass schoolClass = classRepository
            .findByIdAndSchool_IdForUpdate(classId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Class not found in this school."));
        authorize(schoolId, requesterId, platformAdmin, schoolClass);

        Set<Long> enrollmentIds = new HashSet<>();

        for (AttendanceItemRequest item : request.records()) {
            if (!enrollmentIds.add(item.enrollmentId())) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An enrollment cannot appear more than once in an attendance submission.");
            }

            StudentEnrollment enrollment = enrollmentRepository
                .findByIdAndSchoolClass_Id(item.enrollmentId(), classId)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Student enrollment not found in this class."));

            if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Attendance can only be recorded for active student enrollments.");
            }

            if (attendanceRepository.existsByStudentEnrollment_IdAndAttendanceDate(
                    enrollment.getId(), request.attendanceDate())) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Attendance has already been recorded for one or more students on this date.");
            }
        }

        User recorder = userRepository.findById(requesterId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "User not found."));

        List<AttendanceRecord> records = request.records().stream()
            .map(item -> {
                StudentEnrollment enrollment = enrollmentRepository
                    .findByIdAndSchoolClass_Id(item.enrollmentId(), classId)
                    .orElseThrow();

                return new AttendanceRecord(
                    enrollment,
                    request.attendanceDate(),
                    item.status(),
                    recorder);
            })
            .toList();

        List<AttendanceRecord> saved = attendanceRepository.saveAll(records);

        for (AttendanceRecord record : saved) {
            if (record.getStatus() == AttendanceStatus.ABSENT
                    || record.getStatus() == AttendanceStatus.LATE) {
                StudentProfile student = record.getStudentEnrollment().getStudent();
                notificationService.notifyStudentAndGuardians(
                    student,
                    NotificationType.ATTENDANCE,
                    "Attendance alert",
                    student.getAdmissionNumber() + " was marked "
                        + record.getStatus().name().toLowerCase()
                        + " on " + record.getAttendanceDate() + ".");
            }
        }

        return saved.stream().map(AttendanceResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAttendance(
            Long schoolId,
            Long classId,
            LocalDate date,
            Long requesterId,
            boolean platformAdmin) {

        getActiveSchool(schoolId);
        SchoolClass schoolClass = findClass(schoolId, classId);
        authorize(schoolId, requesterId, platformAdmin, schoolClass);

        return attendanceRepository
            .findAllByStudentEnrollment_SchoolClass_IdAndAttendanceDateOrderByStudentEnrollment_Student_AdmissionNumberAsc(
                classId, date)
            .stream()
            .map(AttendanceResponse::new)
            .toList();
    }

    @Transactional(readOnly = true)
    public Page<AttendanceResponse> getAttendancePage(
            Long schoolId, Long classId, LocalDate date,
            Long requesterId, boolean platformAdmin, int page, int size) {

        getActiveSchool(schoolId);
        SchoolClass schoolClass = findClass(schoolId, classId);
        authorize(schoolId, requesterId, platformAdmin, schoolClass);

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(
                        Sort.Order.asc("studentEnrollment.student.admissionNumber"),
                        Sort.Order.asc("id")));

        return attendanceRepository
                .findAllByStudentEnrollment_SchoolClass_IdAndAttendanceDate(
                        classId, date, pageable)
                .map(AttendanceResponse::new);
    }

    @Transactional
    public AttendanceResponse updateAttendance(
            Long schoolId,
            Long classId,
            Long attendanceId,
            Long requesterId,
            boolean platformAdmin,
            UpdateAttendanceRequest request) {

        getActiveSchool(schoolId);
        SchoolClass schoolClass = classRepository
            .findByIdAndSchool_IdForUpdate(classId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Class not found in this school."));
        authorize(schoolId, requesterId, platformAdmin, schoolClass);

        AttendanceRecord record = attendanceRepository
            .findByIdAndStudentEnrollment_SchoolClass_IdAndStudentEnrollment_SchoolClass_School_Id(
                attendanceId, classId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Attendance record not found."));

        AttendanceStatus previousStatus = record.getStatus();

        record.setStatus(request.status());
        AttendanceRecord saved = attendanceRepository.save(record);

        if (previousStatus != saved.getStatus()
                && (saved.getStatus() == AttendanceStatus.ABSENT
                    || saved.getStatus() == AttendanceStatus.LATE)) {
            StudentProfile student = saved.getStudentEnrollment().getStudent();
            notificationService.notifyStudentAndGuardians(
                student,
                NotificationType.ATTENDANCE,
                "Attendance alert",
                student.getAdmissionNumber() + " was marked "
                    + saved.getStatus().name().toLowerCase()
                    + " on " + saved.getAttendanceDate() + ".");
        }

        return new AttendanceResponse(saved);
    }

    private SchoolClass findClass(Long schoolId, Long classId) {
        return classRepository.findByIdAndSchool_Id(classId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Class not found in this school."));
    }

    private School getActiveSchool(Long schoolId) {
        School school = schoolRepository.findById(schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "This school is not active.");
        }

        return school;
    }

    private void authorize(
            Long schoolId,
            Long requesterId,
            boolean platformAdmin,
            SchoolClass schoolClass) {

        if (platformAdmin) return;

        SchoolMembership membership = membershipRepository
            .findByUser_IdAndSchool_Id(requesterId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN, "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Your school membership is not active.");
        }

        if (membership.getRole() == SchoolRole.SCHOOL_ADMIN) return;

        TeacherProfile classTeacher = schoolClass.getClassTeacher();

        if (membership.getRole() == SchoolRole.TEACHER
                && classTeacher != null
                && classTeacher.getMembership().getId().equals(membership.getId())) {
            return;
        }

        throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Only school administrators and the assigned class teacher can manage attendance.");
    }
}
