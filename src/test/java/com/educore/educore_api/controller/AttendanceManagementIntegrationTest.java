
package com.educore.educore_api.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AttendanceManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long schoolId;
    private Long adminUserId;
    private Long classId;
    private Long academicYearId;
    private Long enrollmentId;
    private String attendanceUrl;

    private final LocalDate attendanceDate = LocalDate.of(2026, 12, 28);

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();

        schoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (name, email, onboarding_status)
                VALUES (?, ?, 'ACTIVE')
                RETURNING id
                """, Long.class, "Attendance School " + suffix,
                "attendance-school-" + suffix + "@example.com");

        adminUserId = createUser("Admin " + suffix,
                "admin-" + suffix + "@example.com");

        Long adminMembershipId = createMembership(
                adminUserId, schoolId, "SCHOOL_ADMIN", "ACTIVE");

        academicYearId = jdbcTemplate.queryForObject("""
                INSERT INTO academic_years
                    (school_id, name, start_date, end_date)
                VALUES (?, '2026/2027', '2026-09-01', '2027-07-31')
                RETURNING id
                """, Long.class, schoolId);

        classId = jdbcTemplate.queryForObject("""
                INSERT INTO school_classes
                    (school_id, academic_year_id, name, level, stream)
                VALUES (?, ?, 'Primary 1', 'Primary', 'A')
                RETURNING id
                """, Long.class, schoolId, academicYearId);

        enrollmentId = createEnrollment(suffix);

        attendanceUrl = "/api/schools/" + schoolId
                + "/classes/" + classId + "/attendance";
    }

    @Test
    void adminCanRecordAttendanceForEnrolledStudent() throws Exception {
        String requestBody = """
                {
                    "attendanceDate": "2026-12-28",
                    "records": [
                        {
                            "enrollmentId": %d,
                            "status": "PRESENT"
                        }
                    ]
                }
                """.formatted(enrollmentId);

        mockMvc.perform(post(attendanceUrl)
                        .with(userJwt(adminUserId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].enrollmentId").value(enrollmentId))
                .andExpect(jsonPath("$[0].status").value("PRESENT"))
                .andExpect(jsonPath("$[0].attendanceDate").value("2026-12-28"));
    }

    @Test
    void adminCanRetrieveClassAttendanceByDate() throws Exception {
        recordAttendance("PRESENT");

        mockMvc.perform(get(attendanceUrl)
                        .param("date", "2026-12-28")
                        .with(userJwt(adminUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].enrollmentId").value(enrollmentId))
                .andExpect(jsonPath("$[0].status").value("PRESENT"));
    }

    @Test
    void adminCanUpdateAttendanceStatus() throws Exception {
        String response = recordAttendance("PRESENT");

        Long attendanceId = new tools.jackson.databind.ObjectMapper()
                .readTree(response)
                .get(0)
                .get("id")
                .asLong();

        mockMvc.perform(put(attendanceUrl + "/" + attendanceId)
                        .with(userJwt(adminUserId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "status": "LATE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(attendanceId))
                .andExpect(jsonPath("$.status").value("LATE"));
    }

    @Test
    void updatingAttendanceToSameAlertStatusDoesNotCreateDuplicateNotification()
            throws Exception {
        String response = recordAttendance("PRESENT");

        Long attendanceId = new tools.jackson.databind.ObjectMapper()
                .readTree(response).get(0).get("id").asLong();

        String body = """
                {
                    "status": "LATE"
                }
                """;

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(put(attendanceUrl + "/" + attendanceId)
                            .with(userJwt(adminUserId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("LATE"));
        }

        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM school_notifications
                WHERE student_id = (
                    SELECT student_id FROM student_enrollments WHERE id = ?
                )
                AND type = 'ATTENDANCE'
                """, Integer.class, enrollmentId);

        org.junit.jupiter.api.Assertions.assertEquals(1, count);
    }

    @Test
    void cannotRecordAttendanceTwiceForSameEnrollmentAndDate()
            throws Exception {
        recordAttendance("PRESENT");

        String requestBody = """
                {
                    "attendanceDate": "2026-12-28",
                    "records": [
                        {
                            "enrollmentId": %d,
                            "status": "ABSENT"
                        }
                    ]
                }
                """.formatted(enrollmentId);

        mockMvc.perform(post(attendanceUrl)
                        .with(userJwt(adminUserId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isConflict());
    }

    @Test
    void teacherWithoutClassAssignmentCannotManageAttendance()
            throws Exception {
        String suffix = UUID.randomUUID().toString();

        Long teacherUserId = createUser(
                "Teacher " + suffix,
                "teacher-" + suffix + "@example.com");

        createMembership(teacherUserId, schoolId, "TEACHER", "ACTIVE");

        mockMvc.perform(get(attendanceUrl)
                        .param("date", "2026-12-28")
                        .with(userJwt(teacherUserId)))
                .andExpect(status().isForbidden());
    }


    @Test
    void paginatedAttendanceReturnsMetadataAndEnforcesMaximumPageSize()
            throws Exception {

        recordAttendance("PRESENT");

        mockMvc.perform(get(attendanceUrl + "/page")
                .param("date", attendanceDate.toString())
                .param("page", "0")
                .param("size", "1")
                .with(userJwt(adminUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.content[0].status").value("PRESENT"));

        mockMvc.perform(get(attendanceUrl + "/page")
                .param("date", attendanceDate.toString())
                .param("page", "0")
                .param("size", "500")
                .with(userJwt(adminUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void paginatedAttendanceRequiresClassAuthorization()
            throws Exception {

        String suffix = UUID.randomUUID().toString();
        Long outsiderId = createUser(
                "Outsider " + suffix,
                "outsider-" + suffix + "@example.com");

        mockMvc.perform(get(attendanceUrl + "/page")
                .param("date", attendanceDate.toString())
                .with(userJwt(outsiderId)))
                .andExpect(status().isForbidden());
    }

    private String recordAttendance(String status) throws Exception {
        String requestBody = """
                {
                    "attendanceDate": "2026-12-28",
                    "records": [
                        {
                            "enrollmentId": %d,
                            "status": "%s"
                        }
                    ]
                }
                """.formatted(enrollmentId, status);

        return mockMvc.perform(post(attendanceUrl)
                        .with(userJwt(adminUserId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private Long createEnrollment(String suffix) {
        Long studentUserId = createUser(
                "Student " + suffix,
                "student-" + suffix + "@example.com");

        Long studentMembershipId = createMembership(
                studentUserId, schoolId, "STUDENT", "ACTIVE");

        Long studentProfileId = jdbcTemplate.queryForObject("""
                INSERT INTO student_profiles
                    (membership_id, school_id, admission_number)
                VALUES (?, ?, ?)
                RETURNING id
                """, Long.class, studentMembershipId, schoolId,
                "ADM-" + suffix);

        return jdbcTemplate.queryForObject("""
                INSERT INTO student_enrollments
                    (student_id, school_class_id, academic_year_id, status)
                VALUES (?, ?, ?, 'ACTIVE')
                RETURNING id
                """, Long.class, studentProfileId, classId, academicYearId);
    }

    private Long createUser(String fullName, String email) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO users
                    (full_name, email, password_hash, enabled)
                VALUES (?, ?, ?, true)
                RETURNING id
                """, Long.class, fullName, email, "test-password-hash");
    }

    private Long createMembership(
            Long userId, Long schoolId, String role, String status) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships
                    (user_id, school_id, role, status)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """, Long.class, userId, schoolId, role, status);
    }

    private JwtRequestPostProcessor userJwt(Long userId) {
        return jwt().jwt(token ->
                token.claim("userId", userId).subject(userId.toString()));
    }
}
