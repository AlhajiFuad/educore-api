package com.educore.educore_api.controller;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudentManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long schoolId;
    private Long adminId;
    private Long studentId;
    private Long studentMembershipId;
    private Long academicYearId;
    private Long classId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();

        schoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (
                    name, email, phone_number, address,
                    region, town, onboarding_status
                )
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                "Student Test Academy",
                "school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminId = createUser("Test Administrator", "admin-" + suffix + "@example.com");
        createMembership(adminId, "SCHOOL_ADMIN", "ACTIVE");

        studentId = createUser("Test Student", "student-" + suffix + "@example.com");
        studentMembershipId = createMembership(studentId, "STUDENT", "ACTIVE");

        academicYearId = jdbcTemplate.queryForObject("""
                INSERT INTO academic_years (
                    school_id, name, start_date, end_date
                )
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                "2026/2027",
                java.sql.Date.valueOf("2026-09-01"),
                java.sql.Date.valueOf("2027-07-31"));

        classId = jdbcTemplate.queryForObject("""
                INSERT INTO school_classes (
                    school_id, academic_year_id, name, level, stream
                )
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                academicYearId,
                "Primary 1",
                "Primary",
                "A");
    }

    @Test
    void administratorCanRegisterStudentWithoutLoginAccount() throws Exception {
        mockMvc.perform(post(studentsUrl() + "/register")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "fullName": "Accountless Student",
                            "admissionNumber": "ACC-001",
                            "gender": "Female",
                            "guardianName": "Parent Guardian",
                            "guardianPhone": "0241234567"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Accountless Student"))
                .andExpect(jsonPath("$.admissionNumber").value("ACC-001"));

        Integer accountlessCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM student_profiles
                WHERE school_id = ?
                  AND admission_number = 'ACC-001'
                  AND membership_id IS NULL
                """,
                Integer.class,
                schoolId);

        org.junit.jupiter.api.Assertions.assertEquals(1, accountlessCount);

        mockMvc.perform(post(studentsUrl() + "/register")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "fullName": "Duplicate Student",
                            "admissionNumber": "acc-001"
                        }
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void administratorCanCreateListAndEnrollStudent() throws Exception {
        String response = mockMvc.perform(post(studentsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "membershipId": %d,
                            "admissionNumber": "STU-001",
                            "dateOfBirth": "2015-04-12",
                            "gender": "Female",
                            "guardianName": "Test Guardian",
                            "guardianPhone": "0241234567",
                            "guardianEmail": "guardian@example.com",
                            "address": "Accra"
                        }
                        """.formatted(studentMembershipId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.admissionNumber").value("STU-001"))
                .andExpect(jsonPath("$.fullName").value("Test Student"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long profileId = new tools.jackson.databind.ObjectMapper()
                .readTree(response).get("id").asLong();

        mockMvc.perform(get(studentsUrl())
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].admissionNumber").value("STU-001"));

        mockMvc.perform(post(studentsUrl() + "/" + profileId + "/enrollments")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "academicYearId": %d,
                            "classId": %d
                        }
                        """.formatted(academicYearId, classId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.className").value("Primary 1"));

        mockMvc.perform(get(studentsUrl() + "/" + profileId + "/enrollments")
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].academicYearName").value("2026/2027"));

        mockMvc.perform(get(studentsUrl() + "/" + profileId + "/enrollments/page")
                .param("page", "0")
                .param("size", "1")
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].academicYearName")
                        .value("2026/2027"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.size").value(1));
    }

    @Test
    void paginatedStudentListReturnsSortedPagesAndCapsPageSize() throws Exception {
        createStudent("STU-B-002");

        Long secondStudentUserId = createUser(
                "Another Student", "another-student-" + UUID.randomUUID() + "@example.com");
        Long secondStudentMembershipId = createMembership(
                secondStudentUserId, "STUDENT", "ACTIVE");

        mockMvc.perform(post(studentsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "membershipId": %d,
                            "admissionNumber": "STU-A-001"
                        }
                        """.formatted(secondStudentMembershipId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get(studentsUrl() + "/page")
                .param("page", "0")
                .param("size", "1")
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].admissionNumber").value("STU-A-001"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.size").value(1));

        mockMvc.perform(get(studentsUrl() + "/page")
                .param("page", "0")
                .param("size", "500")
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void admissionNumberMustBeUniqueWithinSchool() throws Exception {
        createStudent("STU-002");

        mockMvc.perform(post(studentsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "membershipId": %d,
                            "admissionNumber": "stu-002"
                        }
                        """.formatted(studentMembershipId)))
                .andExpect(status().isConflict());
    }

    @Test
    void onlyActiveStudentMembershipCanReceiveProfile() throws Exception {
        Long invitedUserId = createUser(
                "Invited Student",
                "invited-" + UUID.randomUUID() + "@example.com");
        Long invitedMembershipId = createMembership(
                invitedUserId, "STUDENT", "INVITED");

        mockMvc.perform(post(studentsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "membershipId": %d,
                            "admissionNumber": "STU-003"
                        }
                        """.formatted(invitedMembershipId)))
                .andExpect(status().isConflict());
    }

    @Test
    void teacherCannotManageStudentProfiles() throws Exception {
        Long teacherId = createUser(
                "Test Teacher",
                "teacher-" + UUID.randomUUID() + "@example.com");
        createMembership(teacherId, "TEACHER", "ACTIVE");

        mockMvc.perform(get(studentsUrl()).with(userJwt(teacherId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicateActiveEnrollmentInSameAcademicYearIsRejected() throws Exception {
        Long profileId = createStudent("STU-004");

        String enrollmentUrl = studentsUrl() + "/" + profileId + "/enrollments";
        String body = """
                {
                    "academicYearId": %d,
                    "classId": %d
                }
                """.formatted(academicYearId, classId);

        mockMvc.perform(post(enrollmentUrl)
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post(enrollmentUrl)
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void administratorCanDeleteStudentWithoutEnrollmentHistory() throws Exception {
        Long profileId = createStudent("STU-DELETE-001");

        mockMvc.perform(delete(studentsUrl() + "/" + profileId)
                .with(userJwt(adminId)))
                .andExpect(status().isNoContent());

        Integer remainingProfiles = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student_profiles WHERE id = ?",
                Integer.class,
                profileId);

        org.junit.jupiter.api.Assertions.assertEquals(0, remainingProfiles);
    }

    @Test
    void studentWithEnrollmentHistoryCannotBeDeleted() throws Exception {
        Long profileId = createStudent("STU-DELETE-002");

        mockMvc.perform(post(studentsUrl() + "/" + profileId + "/enrollments")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "academicYearId": %d,
                            "classId": %d
                        }
                        """.formatted(academicYearId, classId)))
                .andExpect(status().isCreated());

        mockMvc.perform(delete(studentsUrl() + "/" + profileId)
                .with(userJwt(adminId)))
                .andExpect(status().isConflict());

        Integer remainingProfiles = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student_profiles WHERE id = ?",
                Integer.class,
                profileId);

        Integer remainingEnrollments = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student_enrollments WHERE student_id = ?",
                Integer.class,
                profileId);

        org.junit.jupiter.api.Assertions.assertEquals(1, remainingProfiles);
        org.junit.jupiter.api.Assertions.assertEquals(1, remainingEnrollments);
    }

    private Long createStudent(String admissionNumber) throws Exception {
        String response = mockMvc.perform(post(studentsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "membershipId": %d,
                            "admissionNumber": "%s"
                        }
                        """.formatted(studentMembershipId, admissionNumber)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return new tools.jackson.databind.ObjectMapper()
                .readTree(response).get("id").asLong();
    }

    private Long createUser(String fullName, String email) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO users (full_name, email, password_hash, enabled)
                VALUES (?, ?, ?, TRUE)
                RETURNING id
                """,
                Long.class,
                fullName,
                email,
                "test-password-hash");
    }

    private Long createMembership(Long userId, String role, String status) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                userId,
                schoolId,
                role,
                status);
    }

    private String studentsUrl() {
        return "/api/schools/" + schoolId + "/students";
    }

    private RequestPostProcessor userJwt(Long userId) {
        return jwt().jwt(token -> token.claim("userId", userId));
    }
}
