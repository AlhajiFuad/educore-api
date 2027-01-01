package com.educore.educore_api.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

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
public class ReportCardService {

    private final SchoolRepository schoolRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final SchoolClassRepository classRepository;
    private final AcademicTermRepository termRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentScoreRepository scoreRepository;
    private final GradingBandRepository gradingBandRepository;
    private final StudentReportCardRepository reportCardRepository;
    private final StudentReportCardSubjectRepository reportSubjectRepository;
    private final UserRepository userRepository;
    private final StudentGuardianRepository guardianRepository;
    private final NotificationService notificationService;

    public ReportCardService(
            SchoolRepository schoolRepository,
            SchoolMembershipRepository membershipRepository,
            SchoolClassRepository classRepository,
            AcademicTermRepository termRepository,
            StudentEnrollmentRepository enrollmentRepository,
            AssessmentRepository assessmentRepository,
            AssessmentScoreRepository scoreRepository,
            GradingBandRepository gradingBandRepository,
            StudentReportCardRepository reportCardRepository,
            StudentReportCardSubjectRepository reportSubjectRepository,
            UserRepository userRepository,
            StudentGuardianRepository guardianRepository,
            NotificationService notificationService) {
        this.schoolRepository = schoolRepository;
        this.membershipRepository = membershipRepository;
        this.classRepository = classRepository;
        this.termRepository = termRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.assessmentRepository = assessmentRepository;
        this.scoreRepository = scoreRepository;
        this.gradingBandRepository = gradingBandRepository;
        this.reportCardRepository = reportCardRepository;
        this.reportSubjectRepository = reportSubjectRepository;
        this.userRepository = userRepository;
        this.guardianRepository = guardianRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public List<ReportCardResponse> generateClassReportCards(
            Long schoolId,
            Long classId,
            Long termId,
            Long requesterId,
            boolean platformAdmin) {

        School school = getActiveSchool(schoolId);
        SchoolClass schoolClass = getSchoolClass(schoolId, classId);
        authorizeClassAccess(schoolId, requesterId, platformAdmin, schoolClass);

        AcademicTerm term = termRepository
                .findByIdAndAcademicYear_Id(
                        termId, schoolClass.getAcademicYear().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "The selected term does not belong to this class's academic year."));

        if (term.getStartDate().isAfter(term.getEndDate())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The academic term dates are invalid.");
        }

        List<Assessment> assessments = assessmentRepository
                .findAllByClassSubject_SchoolClass_IdOrderByAssessmentDateDesc(
                        classId)
                .stream()
                .filter(a -> !a.getAssessmentDate().isBefore(term.getStartDate())
                        && !a.getAssessmentDate().isAfter(term.getEndDate()))
                .toList();

        User generator = getUser(requesterId);

        List<StudentEnrollment> enrollments = enrollmentRepository
                .findAllBySchoolClass_IdAndAcademicYear_IdAndStatusOrderByStudent_AdmissionNumberAsc(
                        classId,
                        schoolClass.getAcademicYear().getId(),
                        EnrollmentStatus.ACTIVE);

        List<ReportCardResponse> responses = new ArrayList<>();

        for (StudentEnrollment enrollment : enrollments) {
            StudentReportCard reportCard = reportCardRepository
                    .findByStudentEnrollment_IdAndAcademicTerm_Id(
                            enrollment.getId(), termId)
                    .orElseGet(() -> new StudentReportCard(
                            school, term, enrollment, generator));

            if (reportCard.getStatus() == ReportCardStatus.PUBLISHED) {
                responses.add(toResponse(reportCard));
                continue;
            }

            Map<Long, SubjectTotals> totalsBySubject = new LinkedHashMap<>();

            for (Assessment assessment : assessments) {
                AssessmentScore score = scoreRepository
                        .findByAssessment_IdAndStudentEnrollment_Id(
                                assessment.getId(), enrollment.getId())
                        .orElse(null);

                if (score == null) {
                    continue;
                }

                Subject subject = assessment.getClassSubject().getSubject();
                SubjectTotals totals = totalsBySubject.computeIfAbsent(
                        subject.getId(), ignored -> new SubjectTotals(subject));

                totals.add(score.getScore(), assessment.getMaxScore());
            }

            BigDecimal totalScore = BigDecimal.ZERO;
            BigDecimal totalMaximum = BigDecimal.ZERO;
            List<StudentReportCardSubject> subjectRows = new ArrayList<>();

            for (SubjectTotals totals : totalsBySubject.values()) {
                totalScore = totalScore.add(totals.score);
                totalMaximum = totalMaximum.add(totals.maximum);

                BigDecimal percentage = ReportCardCalculations.percentage(
                        totals.score, totals.maximum);
                GradingBand band = findBand(schoolId, percentage);

                subjectRows.add(new StudentReportCardSubject(
                        reportCard,
                        totals.subject,
                        totals.count,
                        totals.score,
                        totals.maximum,
                        percentage,
                        band == null ? null : band.getGrade(),
                        band == null ? null : band.getRemark()));
            }

            BigDecimal overallPercentage =
                    ReportCardCalculations.percentage(totalScore, totalMaximum);
            GradingBand overallBand = findBand(schoolId, overallPercentage);

            reportCard.regenerate(
                    totalScore,
                    totalMaximum,
                    overallPercentage,
                    overallBand == null ? null : overallBand.getGrade(),
                    overallBand == null ? null : overallBand.getRemark());

            reportCard = reportCardRepository.save(reportCard);

            reportSubjectRepository.deleteAllByReportCard_Id(reportCard.getId());
            reportSubjectRepository.saveAll(subjectRows);

            responses.add(toResponse(reportCard));
        }

        return responses;
    }

    @Transactional(readOnly = true)
    public List<ReportCardResponse> getClassReportCards(
            Long schoolId,
            Long classId,
            Long termId,
            Long requesterId,
            boolean platformAdmin) {

        SchoolClass schoolClass = getSchoolClass(schoolId, classId);
        authorizeClassAccess(schoolId, requesterId, platformAdmin, schoolClass);

        termRepository.findByIdAndAcademicYear_Id(
                termId, schoolClass.getAcademicYear().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Academic term not found."));

        return reportCardRepository
                .findAllByStudentEnrollment_SchoolClass_IdAndAcademicTerm_IdOrderByStudentEnrollment_Student_AdmissionNumberAsc(
                        classId, termId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<ReportCardResponse> getClassReportCardsPage(
            Long schoolId,
            Long classId,
            Long termId,
            Long requesterId,
            boolean platformAdmin,
            int page,
            int size) {

        SchoolClass schoolClass = getSchoolClass(schoolId, classId);
        authorizeClassAccess(schoolId, requesterId, platformAdmin, schoolClass);

        termRepository.findByIdAndAcademicYear_Id(
                termId, schoolClass.getAcademicYear().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Academic term not found."));

        validatePage(page, size);

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.ASC,
                        "studentEnrollment.student.admissionNumber")
                        .and(Sort.by(Sort.Direction.ASC, "id")));

        return reportCardRepository
                .findAllByStudentEnrollment_SchoolClass_IdAndAcademicTerm_Id(
                        classId, termId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ReportCardResponse getClassReportCard(
            Long schoolId,
            Long classId,
            Long reportCardId,
            Long requesterId,
            boolean platformAdmin) {

        SchoolClass schoolClass = getSchoolClass(schoolId, classId);
        authorizeClassAccess(schoolId, requesterId, platformAdmin, schoolClass);

        StudentReportCard reportCard = reportCardRepository
                .findByIdAndSchool_Id(reportCardId, schoolId)
                .filter(r -> r.getStudentEnrollment().getSchoolClass()
                        .getId().equals(classId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Report card not found."));

        return toResponse(reportCard);
    }

    @Transactional
    public ReportCardResponse updateRemarks(
            Long schoolId,
            Long classId,
            Long reportCardId,
            Long requesterId,
            boolean platformAdmin,
            UpdateReportCardRemarksRequest request) {

        SchoolClass schoolClass = getSchoolClass(schoolId, classId);
        authorizeClassAccess(schoolId, requesterId, platformAdmin, schoolClass);

        StudentReportCard reportCard = findClassReportCard(
                schoolId, classId, reportCardId);

        if (reportCard.getStatus() == ReportCardStatus.PUBLISHED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Published report cards cannot be edited.");
        }

        reportCard.updateRemarks(
                request.teacherRemark(), request.headteacherRemark());

        return toResponse(reportCardRepository.save(reportCard));
    }

    @Transactional
    public ReportCardResponse publish(
            Long schoolId,
            Long classId,
            Long reportCardId,
            Long requesterId,
            boolean platformAdmin) {

        getActiveSchool(schoolId);
        SchoolClass schoolClass = getSchoolClass(schoolId, classId);
        authorizeClassAccess(schoolId, requesterId, platformAdmin, schoolClass);

        StudentReportCard reportCard = findClassReportCard(
                schoolId, classId, reportCardId);

        if (reportCard.getStatus() == ReportCardStatus.PUBLISHED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This report card is already published.");
        }

        List<StudentReportCardSubject> subjects =
                reportSubjectRepository.findAllByReportCard_IdOrderBySubjectNameSnapshotAsc(
                        reportCardId);

        if (subjects.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A report card must contain at least one assessed subject before publishing.");
        }

        reportCard.publish(getUser(requesterId));
        StudentReportCard saved = reportCardRepository.save(reportCard);

        notificationService.notifyStudentAndGuardians(
                saved.getStudentEnrollment().getStudent(),
                NotificationType.ASSESSMENT_RESULT,
                "Term report card published",
                "Your " + saved.getAcademicTerm().getName()
                        + " report card is now available.");

        return new ReportCardResponse(saved, subjects);
    }

    @Transactional(readOnly = true)
    public List<ReportCardResponse> getParentStudentReportCards(
            Long schoolId, Long studentId, Long requesterId) {

        getActiveSchool(schoolId);
        requireParentStudentAccess(schoolId, studentId, requesterId);

        return reportCardRepository
                .findAllByStudentEnrollment_Student_IdAndSchool_IdAndStatusOrderByAcademicTerm_StartDateDesc(
                        studentId, schoolId, ReportCardStatus.PUBLISHED)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<ReportCardResponse> getParentStudentReportCardsPage(
            Long schoolId,
            Long studentId,
            Long requesterId,
            int page,
            int size) {

        getActiveSchool(schoolId);
        requireParentStudentAccess(schoolId, studentId, requesterId);
        validatePage(page, size);

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "academicTerm.startDate")
                        .and(Sort.by(Sort.Direction.DESC, "id")));

        return reportCardRepository
                .findAllByStudentEnrollment_Student_IdAndSchool_IdAndStatus(
                        studentId, schoolId, ReportCardStatus.PUBLISHED, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ReportCardResponse getParentStudentReportCard(
            Long schoolId,
            Long studentId,
            Long reportCardId,
            Long requesterId) {

        getActiveSchool(schoolId);
        requireParentStudentAccess(schoolId, studentId, requesterId);

        StudentReportCard reportCard = reportCardRepository
                .findByIdAndStudentEnrollment_Student_IdAndSchool_IdAndStatus(
                        reportCardId,
                        studentId,
                        schoolId,
                        ReportCardStatus.PUBLISHED)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Published report card not found."));

        return toResponse(reportCard);
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be zero or greater and size must be positive.");
        }
    }

    private ReportCardResponse toResponse(StudentReportCard reportCard) {
        return new ReportCardResponse(
                reportCard,
                reportSubjectRepository
                        .findAllByReportCard_IdOrderBySubjectNameSnapshotAsc(
                                reportCard.getId()));
    }

    private StudentReportCard findClassReportCard(
            Long schoolId, Long classId, Long reportCardId) {

        return reportCardRepository.findByIdAndSchool_Id(reportCardId, schoolId)
                .filter(r -> r.getStudentEnrollment().getSchoolClass()
                        .getId().equals(classId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Report card not found."));
    }

    private SchoolClass getSchoolClass(Long schoolId, Long classId) {
        SchoolClass schoolClass = classRepository.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Class not found."));

        if (!schoolClass.getSchool().getId().equals(schoolId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Class not found in this school.");
        }
        return schoolClass;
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

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found."));
    }

    private GradingBand findBand(Long schoolId, BigDecimal percentage) {
        return gradingBandRepository
                .findFirstBySchool_IdAndMinimumPercentageLessThanEqualAndMaximumPercentageGreaterThanEqual(
                        schoolId, percentage, percentage)
                .orElse(null);
    }

    private void authorizeClassAccess(
            Long schoolId,
            Long requesterId,
            boolean platformAdmin,
            SchoolClass schoolClass) {

        if (platformAdmin) {
            return;
        }

        SchoolMembership membership = membershipRepository
                .findByUser_IdAndSchool_Id(requesterId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Your school membership is not active.");
        }

        if (membership.getRole() == SchoolRole.SCHOOL_ADMIN) {
            return;
        }

        TeacherProfile classTeacher = schoolClass.getClassTeacher();
        if (membership.getRole() == SchoolRole.TEACHER
                && classTeacher != null
                && classTeacher.getMembership().getUser().getId()
                        .equals(requesterId)) {
            return;
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only a school administrator or the assigned class teacher can manage report cards.");
    }

    private void requireParentStudentAccess(
            Long schoolId, Long studentId, Long requesterId) {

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
    }

    private static class SubjectTotals {
        private final Subject subject;
        private int count;
        private BigDecimal score = BigDecimal.ZERO;
        private BigDecimal maximum = BigDecimal.ZERO;

        private SubjectTotals(Subject subject) {
            this.subject = subject;
        }

        private void add(BigDecimal earned, BigDecimal possible) {
            count++;
            score = score.add(earned);
            maximum = maximum.add(possible);
        }
    }
}
