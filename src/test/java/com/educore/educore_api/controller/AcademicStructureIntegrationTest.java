
package com.educore.educore_api.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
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
class AcademicStructureIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long schoolId;
    private Long adminId;

    private final List<String> schoolEmails = new ArrayList<>();
    private final List<String> userEmails = new ArrayList<>();

    @BeforeEach
    void setUp() {

        String schoolEmail = uniqueEmail("school");
        String adminEmail = uniqueEmail("admin");

        schoolEmails.add(schoolEmail);
        userEmails.add(adminEmail);

        schoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (
                    name, email, phone_number, address,
                    region, town, onboarding_status
                )
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                "Academic Test Academy",
                schoolEmail,
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminId = createUser("Test Administrator", adminEmail);

        createMembership(adminId, schoolId, "SCHOOL_ADMIN", "ACTIVE");
    }

    @AfterEach
    void cleanUp() {
        for (String email : schoolEmails) {
            jdbcTemplate.update("""
                    DELETE FROM school_memberships
                    WHERE school_id = (
                        SELECT id FROM schools WHERE email = ?
                    )
                    """, email);

            jdbcTemplate.update(
                    "DELETE FROM schools WHERE email = ?",
                    email);
        }

        for (String email : userEmails) {
            jdbcTemplate.update("""
                    DELETE FROM refresh_tokens
                    WHERE user_id = (
                        SELECT id FROM users WHERE email = ?
                    )
                    """, email);

            jdbcTemplate.update(
                    "DELETE FROM users WHERE email = ?",
                    email);
        }
    }

    @Test
    void administratorCanCreateAndListAcademicYears() throws Exception {

        mockMvc.perform(post(yearsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "2026/2027",
                            "startDate": "2026-09-01",
                            "endDate": "2027-07-31"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("2026/2027"))
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get(yearsUrl())
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("2026/2027"));
    }

    @Test
    void academicYearDatesMustBeValid() throws Exception {

        mockMvc.perform(post(yearsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "Invalid Year",
                            "startDate": "2027-09-01",
                            "endDate": "2027-08-01"
                        }
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void administratorCanUpdateAndActivateAcademicYear() throws Exception {

        Long yearId = createAcademicYear("2026/2027");

        mockMvc.perform(put(yearsUrl() + "/" + yearId)
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "Updated Academic Year",
                            "startDate": "2026-09-01",
                            "endDate": "2027-07-31"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Academic Year"));

        mockMvc.perform(patch(yearsUrl() + "/" + yearId + "/activate")
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void cannotDeleteActiveAcademicYear() throws Exception {

        Long yearId = createAcademicYear("2026/2027");
        activateYear(yearId);

        mockMvc.perform(delete(yearsUrl() + "/" + yearId)
                .with(userJwt(adminId)))
                .andExpect(status().isConflict());
    }

    @Test
    void administratorCanCreateAndListAcademicTerms() throws Exception {

        Long yearId = createAcademicYear("2026/2027");

        mockMvc.perform(post(yearsUrl() + "/" + yearId + "/terms")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "First Term",
                            "startDate": "2026-09-01",
                            "endDate": "2026-12-15"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("First Term"));

        mockMvc.perform(get(yearsUrl() + "/" + yearId + "/terms")
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("First Term"));
    }

    @Test
    void termDatesMustFallWithinAcademicYear() throws Exception {

        Long yearId = createAcademicYear("2026/2027");

        mockMvc.perform(post(yearsUrl() + "/" + yearId + "/terms")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "Invalid Term",
                            "startDate": "2026-08-01",
                            "endDate": "2026-12-15"
                        }
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void administratorCanCreateUpdateAndDeleteClass() throws Exception {

        Long yearId = createAcademicYear("2026/2027");

        String response = mockMvc.perform(post(classesUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "academicYearId": %d,
                            "name": "Primary 1",
                            "level": "Primary",
                            "stream": "A"
                        }
                        """.formatted(yearId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Primary 1"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long classId = new tools.jackson.databind.ObjectMapper()
                .readTree(response)
                .get("id")
                .asLong();

        mockMvc.perform(put(classesUrl() + "/" + classId)
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "Primary 2",
                            "level": "Primary",
                            "stream": "B"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Primary 2"));

        mockMvc.perform(delete(classesUrl() + "/" + classId)
                .with(userJwt(adminId)))
                .andExpect(status().isNoContent());
    }

    @Test
    void teacherCanBeAssignedAndRemovedFromClass() throws Exception {

        Long yearId = createAcademicYear("2026/2027");
        Long classId = createClass(yearId);

        Long teacherUserId = createUser(
                "Test Teacher",
                uniqueEmail("teacher"));

        Long teacherMembershipId = createMembership(
                teacherUserId, schoolId, "TEACHER", "ACTIVE");

        Long teacherProfileId = jdbcTemplate.queryForObject("""
                INSERT INTO teacher_profiles (membership_id)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                teacherMembershipId);

        mockMvc.perform(put(classesUrl() + "/" + classId + "/teacher")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "teacherId": %d
                        }
                        """.formatted(teacherProfileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teacherId").value(teacherProfileId))
                .andExpect(jsonPath("$.teacherName").value("Test Teacher"));

        mockMvc.perform(delete(classesUrl() + "/" + classId + "/teacher")
                .with(userJwt(adminId)))
                .andExpect(status().isNoContent());
    }

    @Test
    void administratorCannotAccessAnotherSchoolsAcademicRecords()
            throws Exception {

        String otherSchoolEmail = uniqueEmail("other-school");
        schoolEmails.add(otherSchoolEmail);

        Long otherSchoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (
                    name, email, phone_number, address,
                    region, town, onboarding_status
                )
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                "Other Academy",
                otherSchoolEmail,
                "0551234567",
                "Other Address",
                "Greater Accra",
                "Accra");

        mockMvc.perform(get("/api/schools/" + otherSchoolId + "/academic-years")
                .with(userJwt(adminId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void teacherCannotManageAcademicRecords() throws Exception {

        Long teacherUserId = createUser(
                "Non Admin Teacher",
                uniqueEmail("teacher"));

        createMembership(
                teacherUserId, schoolId, "TEACHER", "ACTIVE");

        mockMvc.perform(get(yearsUrl())
                .with(userJwt(teacherUserId)))
                .andExpect(status().isForbidden());
    }


    @Test
    void paginatedAcademicYearsReturnMetadataAndNewestFirst() throws Exception {
        createAcademicYear("2024/2025");
        createAcademicYear("2025/2026");
        createAcademicYear("2026/2027");

        mockMvc.perform(get(yearsUrl() + "/page")
                .with(userJwt(adminId))
                .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value("2026/2027"))
                .andExpect(jsonPath("$.content[1].name").value("2025/2026"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.number").value(0));
    }

    @Test
    void paginatedAcademicTermsReturnMetadataAndChronologicalOrder() throws Exception {
        Long yearId = createAcademicYear("2026/2027");

        jdbcTemplate.update("""
                INSERT INTO academic_terms (
                    academic_year_id, name, start_date, end_date
                ) VALUES (?, ?, ?, ?)
                """, yearId, "Third Term",
                java.sql.Date.valueOf("2027-04-01"),
                java.sql.Date.valueOf("2027-07-31"));
        jdbcTemplate.update("""
                INSERT INTO academic_terms (
                    academic_year_id, name, start_date, end_date
                ) VALUES (?, ?, ?, ?)
                """, yearId, "First Term",
                java.sql.Date.valueOf("2026-09-01"),
                java.sql.Date.valueOf("2026-12-15"));
        jdbcTemplate.update("""
                INSERT INTO academic_terms (
                    academic_year_id, name, start_date, end_date
                ) VALUES (?, ?, ?, ?)
                """, yearId, "Second Term",
                java.sql.Date.valueOf("2027-01-05"),
                java.sql.Date.valueOf("2027-03-31"));

        mockMvc.perform(get(yearsUrl() + "/" + yearId + "/terms/page")
                .with(userJwt(adminId))
                .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value("First Term"))
                .andExpect(jsonPath("$.content[1].name").value("Second Term"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.number").value(0));
    }

    @Test
    void paginatedClassesReturnPageMetadata() throws Exception {
        Long yearId = createAcademicYear("2026/2027");

        jdbcTemplate.update("""
                INSERT INTO school_classes (
                    school_id, academic_year_id, name, level, stream
                ) VALUES (?, ?, ?, ?, ?)
                """, schoolId, yearId, "Primary 3", "Primary", "A");

        jdbcTemplate.update("""
                INSERT INTO school_classes (
                    school_id, academic_year_id, name, level, stream
                ) VALUES (?, ?, ?, ?, ?)
                """, schoolId, yearId, "Primary 1", "Primary", "A");

        jdbcTemplate.update("""
                INSERT INTO school_classes (
                    school_id, academic_year_id, name, level, stream
                ) VALUES (?, ?, ?, ?, ?)
                """, schoolId, yearId, "Primary 2", "Primary", "A");

        mockMvc.perform(get(classesUrl() + "/page")
                .with(userJwt(adminId))
                .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.number").value(0));
    }

    private Long createAcademicYear(String name) {

        return jdbcTemplate.queryForObject("""
                INSERT INTO academic_years (
                    school_id, name, start_date, end_date
                )
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                name,
                java.sql.Date.valueOf("2026-09-01"),
                java.sql.Date.valueOf("2027-07-31"));
    }

    private void activateYear(Long yearId) {

        jdbcTemplate.update("""
                UPDATE academic_years
                SET is_active = TRUE
                WHERE id = ?
                """,
                yearId);
    }

    private Long createClass(Long yearId) {

        return jdbcTemplate.queryForObject("""
                INSERT INTO school_classes (
                    school_id, academic_year_id,
                    name, level, stream
                )
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                yearId,
                "Primary 1",
                "Primary",
                "A");
    }

    private Long createUser(String fullName, String email) {

        userEmails.add(email);

        return jdbcTemplate.queryForObject("""
                INSERT INTO users (
                    full_name, email, password_hash, enabled
                )
                VALUES (?, ?, ?, TRUE)
                RETURNING id
                """,
                Long.class,
                fullName,
                email,
                "test-password-hash");
    }

    private Long createMembership(
            Long userId,
            Long targetSchoolId,
            String role,
            String status) {

        return jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (
                    user_id, school_id, role, status
                )
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                userId,
                targetSchoolId,
                role,
                status);
    }

    private String yearsUrl() {
        return "/api/schools/" + schoolId + "/academic-years";
    }

    private String classesUrl() {
        return "/api/schools/" + schoolId + "/classes";
    }

    private RequestPostProcessor userJwt(Long userId) {
        return jwt().jwt(token -> token.claim("userId", userId));
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.com";
    }
}
