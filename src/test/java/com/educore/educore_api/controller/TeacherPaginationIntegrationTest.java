package com.educore.educore_api.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
class TeacherPaginationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long schoolId;
    private Long adminId;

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
                "Teacher Pagination School",
                "teacher-school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminId = createUser(
                "Teacher Test Admin",
                "teacher-admin-" + suffix + "@example.com");

        createMembership(adminId, "SCHOOL_ADMIN");

        createTeacher("EMP-002", suffix);
        createTeacher("EMP-001", suffix);

        // A teacher belonging to a different school must never appear.
        Long otherSchoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (
                    name, email, phone_number, address,
                    region, town, onboarding_status
                )
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                "Other Teacher School",
                "other-teacher-school-" + suffix + "@example.com",
                "0551234567",
                "Other Address",
                "Greater Accra",
                "Accra");

        Long otherTeacherId = createUser(
                "Other School Teacher",
                "other-teacher-" + suffix + "@example.com");

        Long otherMembershipId = jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, 'TEACHER', 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                otherTeacherId,
                otherSchoolId);

        jdbcTemplate.update("""
                INSERT INTO teacher_profiles (membership_id, employee_number)
                VALUES (?, ?)
                """,
                otherMembershipId,
                "OTHER-SCHOOL-001");
    }

    @Test
    void paginatedTeachersReturnSortedResultsAndCorrectMetadata()
            throws Exception {

        mockMvc.perform(get(baseUrl())
                .param("page", "0")
                .param("size", "1")
                .with(adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].employeeNumber").value("EMP-001"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(1));

        mockMvc.perform(get(baseUrl())
                .param("page", "1")
                .param("size", "1")
                .with(adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].employeeNumber").value("EMP-002"))
                .andExpect(jsonPath("$.number").value(1));
    }

    @Test
    void paginatedTeacherListCapsPageSizeAtOneHundred()
            throws Exception {

        mockMvc.perform(get(baseUrl())
                .param("size", "500")
                .with(adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    @Test
    void onlySchoolAdministratorsCanViewPaginatedTeachers()
            throws Exception {

        Long teacherUserId = createUser(
                "Regular Teacher",
                "regular-teacher-" + UUID.randomUUID() + "@example.com");

        createMembership(teacherUserId, "TEACHER");

        mockMvc.perform(get(baseUrl())
                .with(jwt().jwt(token -> token.claim("userId", teacherUserId))))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUsersCannotViewPaginatedTeachers()
            throws Exception {

        mockMvc.perform(get(baseUrl()))
                .andExpect(status().isUnauthorized());
    }

    private void createTeacher(String employeeNumber, String suffix) {
        Long teacherUserId = createUser(
                "Teacher " + employeeNumber,
                "teacher-" + employeeNumber.toLowerCase() + "-" + suffix + "@example.com");

        Long membershipId = createMembership(teacherUserId, "TEACHER");

        jdbcTemplate.update("""
                INSERT INTO teacher_profiles (membership_id, employee_number)
                VALUES (?, ?)
                """,
                membershipId,
                employeeNumber);
    }

    private Long createUser(String name, String email) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO users (full_name, email, password_hash, enabled)
                VALUES (?, ?, ?, TRUE)
                RETURNING id
                """,
                Long.class,
                name,
                email,
                "test-password-hash");
    }

    private Long createMembership(Long userId, String role) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                userId,
                schoolId,
                role);
    }

    private String baseUrl() {
        return "/api/schools/" + schoolId + "/teachers/page";
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor adminToken() {
        return jwt().jwt(token -> token.claim("userId", adminId));
    }
}
