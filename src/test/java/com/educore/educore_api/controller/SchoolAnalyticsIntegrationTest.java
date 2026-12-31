package com.educore.educore_api.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SchoolAnalyticsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbcTemplate;

    private Long schoolId;
    private Long adminId;
    private Long studentUserId;
    private Long classId;
    private Long yearId;
    private Long enrollmentId;
    private Long subjectId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();

        schoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (name, email, onboarding_status)
                VALUES (?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "Analytics School " + suffix,
                "analytics-school-" + suffix + "@example.com");

        adminId = createUser("Analytics Admin " + suffix,
                "analytics-admin-" + suffix + "@example.com");
        createMembership(adminId, "SCHOOL_ADMIN");

        studentUserId = createUser("Analytics Student " + suffix,
                "analytics-student-" + suffix + "@example.com");
        Long studentMembershipId = createMembership(studentUserId, "STUDENT");

        yearId = jdbcTemplate.queryForObject("""
                INSERT INTO academic_years
                    (school_id, name, start_date, end_date, is_active)
                VALUES (?, '2026/2027', '2026-09-01', '2027-07-31', TRUE)
                RETURNING id
                """, Long.class, schoolId);

        classId = jdbcTemplate.queryForObject("""
                INSERT INTO school_classes
                    (school_id, academic_year_id, name, level, stream)
                VALUES (?, ?, 'Primary 1', 'Primary', 'A') RETURNING id
                """, Long.class, schoolId, yearId);

        Long studentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_profiles
                    (membership_id, school_id, admission_number)
                VALUES (?, ?, ?) RETURNING id
                """, Long.class, studentMembershipId, schoolId,
                "ANALYTICS-" + suffix.substring(0, 8));

        enrollmentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_enrollments
                    (student_id, school_class_id, academic_year_id, status)
                VALUES (?, ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, studentId, classId, yearId);

        subjectId = jdbcTemplate.queryForObject("""
                INSERT INTO subjects (school_id, code, name)
                VALUES (?, 'MATH', 'Mathematics') RETURNING id
                """, Long.class, schoolId);

        Long classSubjectId = jdbcTemplate.queryForObject("""
                INSERT INTO class_subjects (school_class_id, subject_id)
                VALUES (?, ?) RETURNING id
                """, Long.class, classId, subjectId);

        Long assessmentId = jdbcTemplate.queryForObject("""
                INSERT INTO assessments (
                    class_subject_id, title, description, assessment_type,
                    assessment_date, max_score, created_by
                ) VALUES (?, 'Term Test', 'Analytics test', 'EXAM',
                          '2026-12-10', 50, ?) RETURNING id
                """, Long.class, classSubjectId, adminId);

        jdbcTemplate.update("""
                INSERT INTO assessment_scores
                    (assessment_id, student_enrollment_id, score, recorded_by)
                VALUES (?, ?, 40, ?)
                """, assessmentId, enrollmentId, adminId);

        insertAttendance("PRESENT", LocalDate.of(2026, 12, 1));
        insertAttendance("ABSENT", LocalDate.of(2026, 12, 2));
        insertAttendance("LATE", LocalDate.of(2026, 12, 3));
        insertAttendance("EXCUSED", LocalDate.of(2026, 12, 4));

        // A second school's records must never leak into this school's analytics.
        Long otherSchoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (name, email, onboarding_status)
                VALUES (?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "Other Analytics School " + suffix,
                "other-analytics-school-" + suffix + "@example.com");
        Long otherYearId = jdbcTemplate.queryForObject("""
                INSERT INTO academic_years
                    (school_id, name, start_date, end_date, is_active)
                VALUES (?, '2026/2027', '2026-09-01', '2027-07-31', TRUE)
                RETURNING id
                """, Long.class, otherSchoolId);
        Long otherClassId = jdbcTemplate.queryForObject("""
                INSERT INTO school_classes
                    (school_id, academic_year_id, name, level, stream)
                VALUES (?, ?, 'Other Class', 'Primary', 'A') RETURNING id
                """, Long.class, otherSchoolId, otherYearId);
        Long otherMembershipId = createMembershipForSchool(
                createUser("Other Student " + suffix,
                        "other-student-" + suffix + "@example.com"),
                otherSchoolId, "STUDENT");
        Long otherStudentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_profiles
                    (membership_id, school_id, admission_number)
                VALUES (?, ?, 'OTHER-001') RETURNING id
                """, Long.class, otherMembershipId, otherSchoolId);
        Long otherEnrollmentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_enrollments
                    (student_id, school_class_id, academic_year_id, status)
                VALUES (?, ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, otherStudentId, otherClassId, otherYearId);
        Long otherRecorder = createUser("Other Recorder " + suffix,
                "other-recorder-" + suffix + "@example.com");
        jdbcTemplate.update("""
                INSERT INTO attendance_records
                    (student_enrollment_id, attendance_date, status, recorded_by)
                VALUES (?, '2026-12-01', 'PRESENT', ?)
                """, otherEnrollmentId, otherRecorder);
    }

    @Test
    void overviewReturnsSchoolEnrollmentTotalsAndClassBreakdown() throws Exception {
        mockMvc.perform(get(baseUrl() + "/overview")
                        .param("academicYearId", yearId.toString())
                        .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(1))
                .andExpect(jsonPath("$.activeEnrollments").value(1))
                .andExpect(jsonPath("$.classes.length()").value(1))
                .andExpect(jsonPath("$.classes[0].classId").value(classId))
                .andExpect(jsonPath("$.classes[0].totalEnrollments").value(1))
                .andExpect(jsonPath("$.classes[0].activeEnrollments").value(1));
    }

    @Test
    void attendanceAnalyticsCalculatesRatesAndIsSchoolScoped() throws Exception {
        mockMvc.perform(get(baseUrl() + "/attendance")
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-31")
                        .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].classId").value(classId))
                .andExpect(jsonPath("$[0].totalRecords").value(4))
                .andExpect(jsonPath("$[0].present").value(1))
                .andExpect(jsonPath("$[0].absent").value(1))
                .andExpect(jsonPath("$[0].late").value(1))
                .andExpect(jsonPath("$[0].excused").value(1))
                .andExpect(jsonPath("$[0].attended").value(2))
                .andExpect(jsonPath("$[0].attendancePercentage").value(66.67));
    }

    @Test
    void academicPerformanceCalculatesWeightedSubjectPercentage() throws Exception {
        mockMvc.perform(get(baseUrl() + "/academic-performance")
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-31")
                        .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].classId").value(classId))
                .andExpect(jsonPath("$[0].subjectId").value(subjectId))
                .andExpect(jsonPath("$[0].subjectName").value("Mathematics"))
                .andExpect(jsonPath("$[0].assessmentResults").value(1))
                .andExpect(jsonPath("$[0].totalScore").value(40))
                .andExpect(jsonPath("$[0].totalMaxScore").value(50))
                .andExpect(jsonPath("$[0].averagePercentage").value(80.00));
    }

    @Test
    void financialSummaryReusesExistingSchoolFinancialReporting() throws Exception {
        mockMvc.perform(get(baseUrl() + "/financial-summary")
                        .param("academicYearId", yearId.toString())
                        .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignmentCount").value(0))
                .andExpect(jsonPath("$.totalAmountDue").value(0))
                .andExpect(jsonPath("$.currency").value("GHS"));
    }

    @Test
    void studentCannotAccessSchoolAnalytics() throws Exception {
        mockMvc.perform(get(baseUrl() + "/overview")
                        .with(userJwt(studentUserId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotAccessSchoolAnalytics() throws Exception {
        mockMvc.perform(get(baseUrl() + "/overview"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reversedDateRangeIsRejected() throws Exception {
        mockMvc.perform(get(baseUrl() + "/attendance")
                        .param("from", "2026-12-31")
                        .param("to", "2026-12-01")
                        .with(userJwt(adminId)))
                .andExpect(status().isBadRequest());
    }

    private void insertAttendance(String status, LocalDate date) {
        jdbcTemplate.update("""
                INSERT INTO attendance_records
                    (student_enrollment_id, attendance_date, status, recorded_by)
                VALUES (?, ?, ?, ?)
                """, enrollmentId, date, status, adminId);
    }

    private Long createUser(String name, String email) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO users (full_name, email, password_hash, enabled)
                VALUES (?, ?, 'test-password-hash', TRUE) RETURNING id
                """, Long.class, name, email);
    }

    private Long createMembership(Long userId, String role) {
        return createMembershipForSchool(userId, schoolId, role);
    }

    private Long createMembershipForSchool(Long userId, Long targetSchoolId, String role) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, userId, targetSchoolId, role);
    }

    private String baseUrl() {
        return "/api/schools/" + schoolId + "/analytics";
    }

    private RequestPostProcessor userJwt(Long userId) {
        return jwt().jwt(token -> token.claim("userId", userId)
                .subject(userId.toString()));
    }
}
