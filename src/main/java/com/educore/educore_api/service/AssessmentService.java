package com.educore.educore_api.service;

import java.math.BigDecimal;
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
public class AssessmentService {

    private final AssessmentRepository assessmentRepository;
    private final AssessmentScoreRepository scoreRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final SchoolClassRepository classRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final SchoolRepository schoolRepository;
    private final UserRepository userRepository;
    private final GradingBandRepository gradingBandRepository;
    private final NotificationService notificationService;

    public AssessmentService(
            AssessmentRepository assessmentRepository,
            AssessmentScoreRepository scoreRepository,
            ClassSubjectRepository classSubjectRepository,
            SchoolClassRepository classRepository,
            StudentEnrollmentRepository enrollmentRepository,
            SchoolMembershipRepository membershipRepository,
            SchoolRepository schoolRepository,
            UserRepository userRepository,
            GradingBandRepository gradingBandRepository,
            NotificationService notificationService) {

        this.assessmentRepository = assessmentRepository;
        this.scoreRepository = scoreRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.classRepository = classRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.membershipRepository = membershipRepository;
        this.schoolRepository = schoolRepository;
        this.userRepository = userRepository;
        this.gradingBandRepository = gradingBandRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public AssessmentResponse create(
            Long schoolId, Long classId, Long requesterId,
            boolean platformAdmin, CreateAssessmentRequest request) {

        SchoolClass schoolClass = getClass(schoolId, classId);
        authorize(schoolId, requesterId, platformAdmin, schoolClass);

        ClassSubject assignment = classSubjectRepository
                .findByIdAndSchoolClass_Id(request.classSubjectId(), classId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Subject is not assigned to this class."));

        User creator = userRepository.findById(requesterId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found."));

        Assessment assessment = new Assessment(
                assignment, request.title().trim(), request.description(),
                request.assessmentType(), request.assessmentDate(),
                request.maxScore(), creator);

        return new AssessmentResponse(assessmentRepository.save(assessment));
    }

    @Transactional(readOnly = true)
    public List<AssessmentResponse> getAll(
            Long schoolId, Long classId, Long requesterId,
            boolean platformAdmin) {
        SchoolClass schoolClass = getClass(schoolId, classId);
        authorize(schoolId, requesterId, platformAdmin, schoolClass);

        return assessmentRepository
                .findAllByClassSubject_SchoolClass_IdOrderByAssessmentDateDesc(classId)
                .stream().map(AssessmentResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<AssessmentResponse> getAllPage(
            Long schoolId, Long classId, Long requesterId,
            boolean platformAdmin, int page, int size) {

        SchoolClass schoolClass = getClass(schoolId, classId);
        authorize(schoolId, requesterId, platformAdmin, schoolClass);

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(
                        Sort.Order.desc("assessmentDate"),
                        Sort.Order.desc("id")));

        return assessmentRepository
                .findAllByClassSubject_SchoolClass_Id(classId, pageable)
                .map(AssessmentResponse::new);
    }

    @Transactional
    public AssessmentResponse update(
            Long schoolId, Long classId, Long assessmentId,
            Long requesterId, boolean platformAdmin,
            UpdateAssessmentRequest request) {

        SchoolClass schoolClass = getClass(schoolId, classId);
        authorize(schoolId, requesterId, platformAdmin, schoolClass);

        Assessment assessment = findAssessmentForUpdate(assessmentId, classId);
        assessment.setTitle(request.title().trim());
        assessment.setDescription(request.description());
        assessment.setAssessmentType(request.assessmentType());
        assessment.setAssessmentDate(request.assessmentDate());

        if (scoreRepository.findAllByAssessment_IdOrderByStudentEnrollment_Student_AdmissionNumberAsc(
                assessmentId).stream()
                .anyMatch(s -> s.getScore().compareTo(request.maxScore()) > 0)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Maximum score cannot be lower than an existing student score.");
        }

        assessment.setMaxScore(request.maxScore());
        return new AssessmentResponse(assessmentRepository.save(assessment));
    }

    @Transactional
    public void delete(
            Long schoolId, Long classId, Long assessmentId,
            Long requesterId, boolean platformAdmin) {
        SchoolClass schoolClass = getClass(schoolId, classId);
        authorize(schoolId, requesterId, platformAdmin, schoolClass);
        Assessment assessment = findAssessmentForUpdate(assessmentId, classId);

        if (scoreRepository.existsByAssessment_Id(assessmentId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An assessment with recorded student scores cannot be deleted.");
        }

        assessmentRepository.delete(assessment);
    }

    @Transactional
    public List<AssessmentScoreResponse> recordScores(
            Long schoolId, Long classId, Long assessmentId,
            Long requesterId, boolean platformAdmin,
            BulkAssessmentScoresRequest request) {

        SchoolClass schoolClass = getClass(schoolId, classId);
        authorize(schoolId, requesterId, platformAdmin, schoolClass);
        Assessment assessment = findAssessmentForUpdate(assessmentId, classId);

        Set<Long> enrollmentIds = new HashSet<>();
        for (AssessmentScoreItemRequest item : request.records()) {
            if (!enrollmentIds.add(item.enrollmentId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A student enrollment appears more than once.");
            }

            if (item.score().compareTo(assessment.getMaxScore()) > 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A score cannot exceed the assessment maximum.");
            }

            StudentEnrollment enrollment = enrollmentRepository
                    .findByIdAndSchoolClass_Id(item.enrollmentId(), classId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Student enrollment not found in this class."));

            if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Scores can only be recorded for active enrollments.");
            }

            if (scoreRepository.existsByAssessment_IdAndStudentEnrollment_Id(
                    assessmentId, enrollment.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A score already exists for one or more students.");
            }
        }

        User recorder = userRepository.findById(requesterId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found."));

        List<AssessmentScore> scores = request.records().stream()
                .map(item -> new AssessmentScore(
                        assessment,
                        enrollmentRepository.findByIdAndSchoolClass_Id(
                                item.enrollmentId(), classId).orElseThrow(),
                        item.score(),
                        recorder))
                .toList();

        List<AssessmentScore> savedScores = scoreRepository.saveAll(scores);

        for (AssessmentScore score : savedScores) {
            StudentProfile student = score.getStudentEnrollment().getStudent();
            notificationService.notifyStudentAndGuardians(
                student,
                NotificationType.ASSESSMENT_RESULT,
                "Assessment result recorded",
                score.getAssessment().getTitle() + " result recorded for "
                    + student.getAdmissionNumber() + ".");
        }

        return savedScores.stream().map(this::toScoreResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AssessmentScoreResponse> getScores(
            Long schoolId, Long classId, Long assessmentId,
            Long requesterId, boolean platformAdmin) {
        SchoolClass schoolClass = getClass(schoolId, classId);
        authorize(schoolId, requesterId, platformAdmin, schoolClass);
        findAssessment(assessmentId, classId);

        return scoreRepository
                .findAllByAssessment_IdOrderByStudentEnrollment_Student_AdmissionNumberAsc(
                        assessmentId)
                .stream().map(this::toScoreResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<AssessmentScoreResponse> getScoresPage(
            Long schoolId, Long classId, Long assessmentId,
            Long requesterId, boolean platformAdmin, int page, int size) {

        SchoolClass schoolClass = getClass(schoolId, classId);
        authorize(schoolId, requesterId, platformAdmin, schoolClass);
        findAssessment(assessmentId, classId);

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(
                        Sort.Order.asc("studentEnrollment.student.admissionNumber"),
                        Sort.Order.asc("id")));

        return scoreRepository.findAllByAssessment_Id(assessmentId, pageable)
                .map(this::toScoreResponse);
    }

    @Transactional
    public AssessmentScoreResponse updateScore(
            Long schoolId, Long classId, Long assessmentId, Long scoreId,
            Long requesterId, boolean platformAdmin,
            UpdateAssessmentScoreRequest request) {
        SchoolClass schoolClass = getClass(schoolId, classId);
        authorize(schoolId, requesterId, platformAdmin, schoolClass);

        Assessment assessment = findAssessmentForUpdate(assessmentId, classId);
        AssessmentScore score = scoreRepository
                .findByIdAndAssessment_Id(scoreId, assessmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Assessment score not found."));

        if (request.score().compareTo(assessment.getMaxScore()) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Score cannot exceed the assessment maximum.");
        }

        score.setScore(request.score());
        AssessmentScore saved = scoreRepository.save(score);
        StudentProfile student = saved.getStudentEnrollment().getStudent();

        notificationService.notifyStudentAndGuardians(
            student,
            NotificationType.ASSESSMENT_RESULT,
            "Assessment result updated",
            saved.getAssessment().getTitle() + " result updated for "
                + student.getAdmissionNumber() + ".");

        return toScoreResponse(saved);
    }

    private Assessment findAssessment(Long id, Long classId) {
        return assessmentRepository.findByIdAndClassSubject_SchoolClass_Id(
                id, classId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Assessment not found in this class."));
    }

    private Assessment findAssessmentForUpdate(Long id, Long classId) {
        return assessmentRepository.findByIdAndClassSubject_SchoolClass_IdForUpdate(
                id, classId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Assessment not found in this class."));
    }

    private SchoolClass getClass(Long schoolId, Long classId) {
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This school is not active.");
        }

        return classRepository.findByIdAndSchool_Id(classId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Class not found in this school."));
    }

    private void authorize(
            Long schoolId, Long requesterId,
            boolean platformAdmin, SchoolClass schoolClass) {
        if (platformAdmin)
            return;

        SchoolMembership membership = membershipRepository
                .findByUser_IdAndSchool_Id(requesterId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Your membership is not active.");
        }

        if (membership.getRole() == SchoolRole.SCHOOL_ADMIN)
            return;

        TeacherProfile teacher = schoolClass.getClassTeacher();
        if (membership.getRole() == SchoolRole.TEACHER
                && teacher != null
                && teacher.getMembership().getId().equals(membership.getId())) {
            return;
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only school administrators and the assigned class teacher can manage assessments.");
    }

    private AssessmentScoreResponse toScoreResponse(AssessmentScore score) {
        BigDecimal percentage = score.getScore()
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        score.getAssessment().getMaxScore(),
                        2,
                        java.math.RoundingMode.HALF_UP);

        Long schoolId = score.getAssessment()
                .getClassSubject().getSchoolClass().getSchool().getId();

        GradingBand band = gradingBandRepository
                .findFirstBySchool_IdAndMinimumPercentageLessThanEqualAndMaximumPercentageGreaterThanEqual(
                        schoolId, percentage, percentage)
                .orElse(null);

        return new AssessmentScoreResponse(
                score,
                band == null ? null : band.getGrade(),
                band == null ? null : band.getRemark());
    }
}
