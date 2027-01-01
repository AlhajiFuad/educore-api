package com.educore.educore_api.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.entity.*;
import com.educore.educore_api.enums.*;
import com.educore.educore_api.repository.*;

@Service
public class StudentProgressService {

    private final SchoolRepository schoolRepository;
    private final StudentProfileRepository studentRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final StudentGuardianRepository guardianRepository;
    private final AttendanceRepository attendanceRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final AssessmentScoreRepository scoreRepository;
    private final GradingBandRepository gradingBandRepository;
    private final StudentReportCardRepository reportCardRepository;
    private final StudentReportCardSubjectRepository reportSubjectRepository;

    public StudentProgressService(
            SchoolRepository schoolRepository,
            StudentProfileRepository studentRepository,
            SchoolMembershipRepository membershipRepository,
            StudentGuardianRepository guardianRepository,
            AttendanceRepository attendanceRepository,
            StudentEnrollmentRepository enrollmentRepository,
            AssessmentScoreRepository scoreRepository,
            GradingBandRepository gradingBandRepository,
            StudentReportCardRepository reportCardRepository,
            StudentReportCardSubjectRepository reportSubjectRepository) {

        this.schoolRepository = schoolRepository;
        this.studentRepository = studentRepository;
        this.membershipRepository = membershipRepository;
        this.guardianRepository = guardianRepository;
        this.attendanceRepository = attendanceRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.scoreRepository = scoreRepository;
        this.gradingBandRepository = gradingBandRepository;
        this.reportCardRepository = reportCardRepository;
        this.reportSubjectRepository = reportSubjectRepository;
    }

    @Transactional(readOnly = true)
    public StudentAcademicProgressResponse getMyProgress(
            Long schoolId, Long requesterId) {

        getActiveSchool(schoolId);

        SchoolMembership membership = membershipRepository
                .findByUser_IdAndSchool_Id(requesterId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getRole() != SchoolRole.STUDENT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "An active student membership is required.");
        }

        StudentProfile student = studentRepository
                .findByMembership_User_IdAndSchool_Id(requesterId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student profile not found."));

        return buildProgress(student, schoolId);
    }

    @Transactional(readOnly = true)
    public StudentAcademicProgressResponse getParentStudentProgress(
            Long schoolId, Long studentId, Long requesterId) {

        getActiveSchool(schoolId);

        SchoolMembership membership = membershipRepository
                .findByUser_IdAndSchool_Id(requesterId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getRole() != SchoolRole.PARENT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "An active parent membership is required.");
        }

        guardianRepository
                .findByParentMembership_User_IdAndStudent_IdAndSchool_IdAndCanAccessPortalTrue(
                        requesterId, studentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not have portal access to this student."));

        StudentProfile student = studentRepository
                .findByIdAndSchool_Id(studentId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Student not found."));

        return buildProgress(student, schoolId);
    }

    private StudentAcademicProgressResponse buildProgress(
            StudentProfile student, Long schoolId) {

        List<AttendanceRecord> attendanceRecords = attendanceRepository
                .findAllByStudentEnrollment_Student_IdAndStudentEnrollment_SchoolClass_School_IdOrderByAttendanceDateDesc(
                        student.getId(), schoolId);

        AttendanceSummaryResponse summary = summarizeAttendance(attendanceRecords);

        List<AttendanceResponse> attendance = attendanceRecords.stream()
                .map(AttendanceResponse::new)
                .toList();

        List<StudentEnrollment> enrollments = enrollmentRepository
                .findAllByStudent_IdOrderByEnrolledAtDesc(student.getId())
                .stream()
                .filter(e -> e.getSchoolClass().getSchool().getId().equals(schoolId))
                .toList();

        List<AssessmentScore> scores = enrollments.stream()
                .flatMap(enrollment ->
                        scoreRepository
                                .findAllByStudentEnrollment_IdOrderByAssessment_AssessmentDateDesc(
                                        enrollment.getId())
                                .stream())
                .sorted(Comparator.comparing(
                        (AssessmentScore score) ->
                                score.getAssessment().getAssessmentDate())
                        .reversed())
                .toList();

        List<AssessmentScoreResponse> results = scores.stream()
                .map(this::toScoreResponse)
                .toList();

        List<ReportCardResponse> reportCards = reportCardRepository
                .findAllByStudentEnrollment_Student_IdAndSchool_IdAndStatusOrderByAcademicTerm_StartDateDesc(
                        student.getId(), schoolId, ReportCardStatus.PUBLISHED)
                .stream()
                .map(card -> new ReportCardResponse(
                        card,
                        reportSubjectRepository
                                .findAllByReportCard_IdOrderBySubjectNameSnapshotAsc(
                                        card.getId())))
                .toList();

        return new StudentAcademicProgressResponse(
                new StudentResponse(student),
                summary,
                attendance,
                results,
                reportCards);
    }

    private AttendanceSummaryResponse summarizeAttendance(
            List<AttendanceRecord> records) {

        long present = records.stream()
                .filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();

        long absent = records.stream()
                .filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();

        long late = records.stream()
                .filter(r -> r.getStatus() == AttendanceStatus.LATE).count();

        long excused = records.stream()
                .filter(r -> r.getStatus() == AttendanceStatus.EXCUSED).count();

        long attended = present + late;
        long scheduled = records.size() - excused;

        BigDecimal percentage = scheduled == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(attended)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(scheduled), 2, RoundingMode.HALF_UP);

        return new AttendanceSummaryResponse(
                records.size(), present, absent, late, excused,
                attended, percentage);
    }

    private AssessmentScoreResponse toScoreResponse(AssessmentScore score) {

        BigDecimal percentage = score.getScore()
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        score.getAssessment().getMaxScore(),
                        2,
                        RoundingMode.HALF_UP);

        Long schoolId = score.getAssessment()
                .getClassSubject()
                .getSchoolClass()
                .getSchool()
                .getId();

        GradingBand band = gradingBandRepository
                .findFirstBySchool_IdAndMinimumPercentageLessThanEqualAndMaximumPercentageGreaterThanEqual(
                        schoolId, percentage, percentage)
                .orElse(null);

        return new AssessmentScoreResponse(
                score,
                band == null ? null : band.getGrade(),
                band == null ? null : band.getRemark());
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
}
