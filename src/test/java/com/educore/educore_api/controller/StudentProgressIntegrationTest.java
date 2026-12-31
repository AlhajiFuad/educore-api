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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudentProgressIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbcTemplate;

    private Long schoolId;
    private Long studentUserId;
    private Long parentUserId;
    private Long unrelatedParentUserId;
    private Long studentId;
    private Long enrollmentId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();

        schoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (name, email, onboarding_status)
                VALUES (?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "Progress School " + suffix,
                "progress-school-" + suffix + "@example.com");

        Long yearId = jdbcTemplate.queryForObject("""
                INSERT INTO academic_years
                    (school_id, name, start_date, end_date)
                VALUES (?, '2026/2027', '2026-09-01', '2027-07-31')
                RETURNING id
                """, Long.class, schoolId);

        Long classId = jdbcTemplate.queryForObject("""
                INSERT INTO school_classes
                    (school_id, academic_year_id, name, level, stream)
                VALUES (?, ?, 'Primary 1', 'Primary', 'A')
                RETURNING id
                """, Long.class, schoolId, yearId);

        studentUserId = createUser("Student " + suffix,
                "progress-student-" + suffix + "@example.com");
        Long studentMembershipId = createMembership(studentUserId, "STUDENT");

        studentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_profiles
                    (membership_id, school_id, admission_number)
                VALUES (?, ?, ?) RETURNING id
                """, Long.class, studentMembershipId, schoolId,
                "PROGRESS-" + suffix.substring(0, 8));

        enrollmentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_enrollments
                    (student_id, school_class_id, academic_year_id, status)
                VALUES (?, ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, studentId, classId, yearId);

        parentUserId = createUser("Parent " + suffix,
                "progress-parent-" + suffix + "@example.com");
        Long parentMembershipId = createMembership(parentUserId, "PARENT");

        unrelatedParentUserId = createUser("Unrelated Parent " + suffix,
                "progress-unrelated-" + suffix + "@example.com");
        createMembership(unrelatedParentUserId, "PARENT");

        jdbcTemplate.update("""
                INSERT INTO student_guardians (
                    school_id, student_id, parent_membership_id,
                    relationship, is_primary_contact,
                    is_emergency_contact, can_access_portal
                )
                VALUES (?, ?, ?, 'MOTHER', TRUE, TRUE, TRUE)
                """, schoolId, studentId, parentMembershipId);

        insertAttendance("PRESENT", LocalDate.of(2026, 12, 1));
        insertAttendance("PRESENT", LocalDate.of(2026, 12, 2));
        insertAttendance("ABSENT", LocalDate.of(2026, 12, 3));
        insertAttendance("LATE", LocalDate.of(2026, 12, 4));
        insertAttendance("EXCUSED", LocalDate.of(2026, 12, 5));
    }

    @Test
    void studentCanViewOwnProgressAndAttendanceSummary() throws Exception {
        mockMvc.perform(get(studentProgressUrl()).with(userJwt(studentUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.student.id").value(studentId))
                .andExpect(jsonPath("$.attendanceSummary.totalRecords").value(5))
                .andExpect(jsonPath("$.attendanceSummary.present").value(2))
                .andExpect(jsonPath("$.attendanceSummary.absent").value(1))
                .andExpect(jsonPath("$.attendanceSummary.late").value(1))
                .andExpect(jsonPath("$.attendanceSummary.excused").value(1))
                .andExpect(jsonPath("$.attendanceSummary.attended").value(3))
                .andExpect(jsonPath("$.attendanceSummary.attendancePercentage").value(75.00))
                .andExpect(jsonPath("$.attendance.length()").value(5))
                .andExpect(jsonPath("$.assessmentResults.length()").value(0))
                .andExpect(jsonPath("$.publishedReportCards.length()").value(0));
    }

    @Test
    void linkedParentCanViewStudentProgress() throws Exception {
        mockMvc.perform(get(parentProgressUrl()).with(userJwt(parentUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.student.id").value(studentId))
                .andExpect(jsonPath("$.attendanceSummary.totalRecords").value(5))
                .andExpect(jsonPath("$.attendanceSummary.attendancePercentage").value(75.00));
    }

    @Test
    void unrelatedParentCannotViewStudentProgress() throws Exception {
        mockMvc.perform(get(parentProgressUrl()).with(userJwt(unrelatedParentUserId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCannotUseParentProgressEndpoint() throws Exception {
        mockMvc.perform(get(parentProgressUrl()).with(userJwt(studentUserId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotViewStudentProgress() throws Exception {
        mockMvc.perform(get(studentProgressUrl()))
                .andExpect(status().isUnauthorized());
    }

    private void insertAttendance(String status, LocalDate date) {
        Long recorderId = createUser("Progress Test Admin",
                "progress-recorder-" + UUID.randomUUID() + "@example.com");

        jdbcTemplate.update("""
                INSERT INTO attendance_records
                    (student_enrollment_id, attendance_date, status, recorded_by)
                VALUES (?, ?, ?, ?)
                """, enrollmentId, date, status, recorderId);
    }

    private Long createUser(String name, String email) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO users (full_name, email, password_hash, enabled)
                VALUES (?, ?, 'test-password-hash', TRUE)
                RETURNING id
                """, Long.class, name, email);
    }

    private Long createMembership(Long userId, String role) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, ?, 'ACTIVE')
                RETURNING id
                """, Long.class, userId, schoolId, role);
    }

    private String studentProgressUrl() {
        return "/api/schools/" + schoolId + "/student/progress";
    }

    private String parentProgressUrl() {
        return "/api/schools/" + schoolId
                + "/parent/students/" + studentId + "/progress";
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor userJwt(Long userId) {
        return jwt().jwt(token -> token.claim("userId", userId).subject(userId.toString()));
    }
}
