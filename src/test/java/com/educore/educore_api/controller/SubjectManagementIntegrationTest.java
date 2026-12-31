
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
class SubjectManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long schoolId;
    private Long adminId;
    private Long teacherId;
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
                "Subject Test Academy",
                "school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminId = createUser("Test Administrator", "admin-" + suffix + "@example.com");
        createMembership(adminId, "SCHOOL_ADMIN", "ACTIVE");

        teacherId = createUser("Test Teacher", "teacher-" + suffix + "@example.com");
        createMembership(teacherId, "TEACHER", "ACTIVE");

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
    void administratorCanCreateListUpdateAndDeleteSubject() throws Exception {
        String response = mockMvc.perform(post(subjectsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "code": "MATH",
                            "name": "Mathematics",
                            "description": "Core mathematics subject"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("MATH"))
                .andExpect(jsonPath("$.name").value("Mathematics"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long subjectId = new tools.jackson.databind.ObjectMapper()
                .readTree(response).get("id").asLong();

        mockMvc.perform(get(subjectsUrl())
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Mathematics"));

        mockMvc.perform(put(subjectsUrl() + "/" + subjectId)
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "code": "MATH",
                            "name": "Advanced Mathematics",
                            "description": "Updated description"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Advanced Mathematics"));

        mockMvc.perform(delete(subjectsUrl() + "/" + subjectId)
                .with(userJwt(adminId)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(subjectsUrl() + "/" + subjectId)
                .with(userJwt(adminId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void subjectCodeMustBeUniqueWithinSchool() throws Exception {
        createSubject("MATH", "Mathematics");

        mockMvc.perform(post(subjectsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "code": "math",
                            "name": "Further Mathematics"
                        }
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void subjectNameMustBeUniqueWithinSchool() throws Exception {
        createSubject("MATH", "Mathematics");

        mockMvc.perform(post(subjectsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "code": "MAT2",
                            "name": "mathematics"
                        }
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void administratorCanAssignListAndRemoveSubjectFromClass() throws Exception {
        Long subjectId = createSubject("ENG", "English");

        String assignmentsUrl = classSubjectsUrl();

        String response = mockMvc.perform(post(assignmentsUrl)
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "subjectId": %d
                        }
                        """.formatted(subjectId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectName").value("English"))
                .andExpect(jsonPath("$.className").value("Primary 1"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long assignmentId = new tools.jackson.databind.ObjectMapper()
                .readTree(response).get("id").asLong();

        mockMvc.perform(get(assignmentsUrl)
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectCode").value("ENG"));

        mockMvc.perform(delete(assignmentsUrl + "/" + assignmentId)
                .with(userJwt(adminId)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(assignmentsUrl)
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void duplicateClassSubjectAssignmentIsRejected() throws Exception {
        Long subjectId = createSubject("SCI", "Science");

        String body = """
                {
                    "subjectId": %d
                }
                """.formatted(subjectId);

        mockMvc.perform(post(classSubjectsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post(classSubjectsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void teacherCannotManageSubjects() throws Exception {
        mockMvc.perform(get(subjectsUrl())
                .with(userJwt(teacherId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void subjectCannotBeAccessedThroughAnotherSchool() throws Exception {
        Long otherSchoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (
                    name, email, onboarding_status
                )
                VALUES (?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                "Other Academy",
                "other-" + UUID.randomUUID() + "@example.com");

        Long otherSubjectId = jdbcTemplate.queryForObject("""
                INSERT INTO subjects (school_id, code, name)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                otherSchoolId,
                "BIO",
                "Biology");

        mockMvc.perform(get(subjectsUrl() + "/" + otherSubjectId)
                .with(userJwt(adminId)))
                .andExpect(status().isNotFound());
    }


    @Test
    void paginatedSubjectsReturnSortedPagesAndMetadata() throws Exception {
        createSubject("ZOO", "Zoology");
        createSubject("BIO", "Biology");
        createSubject("CHEM", "Chemistry");

        mockMvc.perform(get(subjectsUrl() + "/page")
                .with(userJwt(adminId))
                .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.content[0].code").value("BIO"));
    }

    @Test
    void paginatedClassSubjectsReturnPageMetadata() throws Exception {
        Long biologyId = createSubject("BIO", "Biology");
        Long chemistryId = createSubject("CHEM", "Chemistry");
        Long englishId = createSubject("ENG", "English");

        for (Long subjectId : java.util.List.of(
                biologyId, chemistryId, englishId)) {
            mockMvc.perform(post(classSubjectsUrl())
                    .with(userJwt(adminId))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "subjectId": %d }
                            """.formatted(subjectId)))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(get(classSubjectsUrl() + "/page")
                .with(userJwt(adminId))
                .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    private Long createSubject(String code, String name) throws Exception {
        String response = mockMvc.perform(post(subjectsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "code": "%s",
                            "name": "%s"
                        }
                        """.formatted(code, name)))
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

    private void createMembership(Long userId, String role, String status) {
        jdbcTemplate.update("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, ?, ?)
                """,
                userId,
                schoolId,
                role,
                status);
    }

    private String subjectsUrl() {
        return "/api/schools/" + schoolId + "/subjects";
    }

    private String classSubjectsUrl() {
        return "/api/schools/" + schoolId
                + "/classes/" + classId + "/subjects";
    }

    private RequestPostProcessor userJwt(Long userId) {
        return jwt().jwt(token -> token.claim("userId", userId));
    }
}
