package com.educore.educore_api.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.entity.*;
import com.educore.educore_api.enums.*;
import com.educore.educore_api.repository.*;

@Service
public class SchoolAnalyticsService {

    private final SchoolRepository schoolRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final AcademicYearRepository academicYearRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final AssessmentScoreRepository scoreRepository;
    private final FinancialReportService financialReportService;

    public SchoolAnalyticsService(
            SchoolRepository schoolRepository,
            SchoolMembershipRepository membershipRepository,
            AcademicYearRepository academicYearRepository,
            StudentEnrollmentRepository enrollmentRepository,
            AttendanceRepository attendanceRepository,
            AssessmentScoreRepository scoreRepository,
            FinancialReportService financialReportService) {
        this.schoolRepository = schoolRepository;
        this.membershipRepository = membershipRepository;
        this.academicYearRepository = academicYearRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.scoreRepository = scoreRepository;
        this.financialReportService = financialReportService;
    }

    @Transactional(readOnly = true)
    public SchoolAnalyticsOverviewResponse getOverview(
            Long schoolId, Long requesterId, boolean platformAdmin,
            Long academicYearId) {

        authorize(schoolId, requesterId, platformAdmin);
        Long yearId = resolveAcademicYear(schoolId, academicYearId);

        List<StudentEnrollment> enrollments =
                enrollmentRepository.findAllBySchoolClass_School_IdAndAcademicYear_Id(
                        schoolId, yearId);

        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (EnrollmentStatus status : EnrollmentStatus.values()) {
            statusCounts.put(status.name(),
                    enrollments.stream().filter(e -> e.getStatus() == status).count());
        }

        Map<Long, List<StudentEnrollment>> byClass = enrollments.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getSchoolClass().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<ClassEnrollmentAnalyticsResponse> classes = byClass.values().stream()
                .map(items -> {
                    SchoolClass schoolClass = items.get(0).getSchoolClass();
                    return new ClassEnrollmentAnalyticsResponse(
                            schoolClass.getId(),
                            schoolClass.getName(),
                            items.size(),
                            items.stream().filter(e ->
                                    e.getStatus() == EnrollmentStatus.ACTIVE).count());
                })
                .sorted(Comparator.comparing(
                        ClassEnrollmentAnalyticsResponse::className))
                .toList();

        long active = enrollments.stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE).count();

        return new SchoolAnalyticsOverviewResponse(
                enrollments.stream().map(e -> e.getStudent().getId()).distinct().count(),
                active,
                enrollments.size() - active,
                statusCounts,
                classes);
    }

    @Transactional(readOnly = true)
    public List<ClassAttendanceAnalyticsResponse> getAttendance(
            Long schoolId, Long requesterId, boolean platformAdmin,
            LocalDate from, LocalDate to) {

        authorize(schoolId, requesterId, platformAdmin);
        validateDates(from, to);

        if (from == null || to == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Both from and to dates are required.");
        }

        List<AttendanceRecord> records =
                attendanceRepository
                        .findAllByStudentEnrollment_SchoolClass_School_IdAndAttendanceDateBetween(
                                schoolId, from, to);

        Map<Long, List<AttendanceRecord>> byClass = records.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getStudentEnrollment().getSchoolClass().getId()));

        List<ClassAttendanceAnalyticsResponse> results = new ArrayList<>();

        for (List<AttendanceRecord> items : byClass.values()) {
            SchoolClass schoolClass =
                    items.get(0).getStudentEnrollment().getSchoolClass();

            long present = countAttendance(items, AttendanceStatus.PRESENT);
            long absent = countAttendance(items, AttendanceStatus.ABSENT);
            long late = countAttendance(items, AttendanceStatus.LATE);
            long excused = countAttendance(items, AttendanceStatus.EXCUSED);
            long attended = present + late;
            long scheduled = items.size() - excused;

            BigDecimal percentage = scheduled == 0
                    ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.valueOf(attended * 100)
                            .divide(BigDecimal.valueOf(scheduled), 2, RoundingMode.HALF_UP);

            results.add(new ClassAttendanceAnalyticsResponse(
                    schoolClass.getId(), schoolClass.getName(),
                    items.size(), present, absent, late, excused,
                    attended, percentage));
        }

        return results.stream()
                .sorted(Comparator.comparing(
                        ClassAttendanceAnalyticsResponse::className))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubjectPerformanceAnalyticsResponse> getAcademicPerformance(
            Long schoolId, Long requesterId, boolean platformAdmin,
            LocalDate from, LocalDate to) {

        authorize(schoolId, requesterId, platformAdmin);
        validateDates(from, to);

        if (from == null || to == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Both from and to dates are required.");
        }

        List<AssessmentScore> scores =
                scoreRepository
                        .findAllByAssessment_ClassSubject_SchoolClass_School_IdAndAssessment_AssessmentDateBetween(
                                schoolId, from, to);

        Map<String, List<AssessmentScore>> grouped = scores.stream()
                .collect(Collectors.groupingBy(score ->
                        score.getAssessment().getClassSubject().getSchoolClass().getId()
                        + ":" + score.getAssessment().getClassSubject().getSubject().getId()));

        List<SubjectPerformanceAnalyticsResponse> results = new ArrayList<>();

        for (List<AssessmentScore> items : grouped.values()) {
            Assessment firstAssessment = items.get(0).getAssessment();
            SchoolClass schoolClass =
                    firstAssessment.getClassSubject().getSchoolClass();
            Subject subject = firstAssessment.getClassSubject().getSubject();

            BigDecimal totalScore = items.stream()
                    .map(AssessmentScore::getScore)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal totalMax = items.stream()
                    .map(score -> score.getAssessment().getMaxScore())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal average = totalMax.signum() == 0
                    ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                    : totalScore.multiply(BigDecimal.valueOf(100))
                            .divide(totalMax, 2, RoundingMode.HALF_UP);

            results.add(new SubjectPerformanceAnalyticsResponse(
                    schoolClass.getId(), schoolClass.getName(),
                    subject.getId(), subject.getName(),
                    items.size(), totalScore, totalMax, average));
        }

        return results.stream()
                .sorted(Comparator
                        .comparing(SubjectPerformanceAnalyticsResponse::className)
                        .thenComparing(SubjectPerformanceAnalyticsResponse::subjectName))
                .toList();
    }

    @Transactional(readOnly = true)
    public FinancialReportSummaryResponse getFinancialSummary(
            Long schoolId, Long requesterId, boolean platformAdmin,
            Long academicYearId, Long classId, LocalDate from, LocalDate to) {

        authorize(schoolId, requesterId, platformAdmin);

        return financialReportService.getSummary(
                schoolId, requesterId, platformAdmin,
                academicYearId, classId, from, to);
    }

    private long countAttendance(
            List<AttendanceRecord> records, AttendanceStatus status) {
        return records.stream().filter(r -> r.getStatus() == status).count();
    }

    private Long resolveAcademicYear(Long schoolId, Long academicYearId) {
        if (academicYearId != null) {
            return academicYearRepository.findByIdAndSchool_Id(academicYearId, schoolId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Academic year not found for this school."))
                    .getId();
        }

        return academicYearRepository.findFirstBySchool_IdAndActiveTrue(schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No active academic year was found."))
                .getId();
    }

    private void validateDates(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The start date cannot be after the end date.");
        }
    }

    private void authorize(
            Long schoolId, Long requesterId, boolean platformAdmin) {

        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This school is not active.");
        }

        if (platformAdmin) return;

        SchoolMembership membership = membershipRepository
                .findByUser_IdAndSchool_Id(requesterId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getRole() != SchoolRole.SCHOOL_ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only active school administrators can view school analytics.");
        }
    }
}
