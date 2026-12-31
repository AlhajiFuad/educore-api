package com.educore.educore_api.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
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

import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportCardIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private Long schoolId;
    private Long adminId;
    private Long parentId;
    private Long unrelatedParentId;
    private Long studentId;
    private Long enrollmentId;
    private Long classId;
    private Long termId;
    private Long classSubjectId;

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
                "Report Card School " + suffix,
                "report-card-school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminId = createUser(
                "Report Card Admin",
                "report-admin-" + suffix + "@example.com");
        createMembership(adminId, "SCHOOL_ADMIN");

        parentId = createUser(
                "Report Card Parent",
                "report-parent-" + suffix + "@example.com");
        Long parentMembershipId = createMembership(parentId, "PARENT");

        unrelatedParentId = createUser(
                "Unlinked Parent",
                "unlinked-parent-" + suffix + "@example.com");
        createMembership(unrelatedParentId, "PARENT");

        Long academicYearId = jdbcTemplate.queryForObject("""
                INSERT INTO academic_years (
                    school_id, name, start_date, end_date, is_active
                )
                VALUES (?, ?, ?, ?, TRUE)
                RETURNING id
                """,
                Long.class,
                schoolId,
                "2026/2027",
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 7, 31));

        termId = jdbcTemplate.queryForObject("""
                INSERT INTO academic_terms (
                    academic_year_id, name, start_date, end_date
                )
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                academicYearId,
                "First Term",
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 12, 31));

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

        Long subjectId = jdbcTemplate.queryForObject("""
                INSERT INTO subjects (school_id, code, name)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                "MATH",
                "Mathematics");

        classSubjectId = jdbcTemplate.queryForObject("""
                INSERT INTO class_subjects (school_class_id, subject_id)
                VALUES (?, ?)
                RETURNING id
                """,
                Long.class,
                classId,
                subjectId);

        Long studentUserId = createUser(
                "Report Card Student",
                "report-student-" + suffix + "@example.com");
        Long studentMembershipId = createMembership(
                studentUserId, "STUDENT");

        studentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_profiles (
                    membership_id, school_id, admission_number
                )
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                studentMembershipId,
                schoolId,
                "REPORT-" + suffix.substring(0, 8));

        enrollmentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_enrollments (
                    student_id, school_class_id, academic_year_id, status
                )
                VALUES (?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                studentId,
                classId,
                academicYearId);

        jdbcTemplate.update("""
                INSERT INTO student_guardians (
                    school_id, student_id, parent_membership_id,
                    relationship, is_primary_contact,
                    is_emergency_contact, can_access_portal
                )
                VALUES (?, ?, ?, 'MOTHER', TRUE, TRUE, TRUE)
                """,
                schoolId,
                studentId,
                parentMembershipId);
    }

    @Test
    void reportCardCanBeGeneratedPublishedAndViewedByLinkedParent()
            throws Exception {

        Long assessmentId = createAssessment();
        Long scoreId = recordScore(assessmentId, 45);

        String generated = mockMvc.perform(post(
                reportCardsUrl() + "/generate")
                .with(userJwt(adminId))
                .param("termId", termId.toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].status").value("DRAFT"))
                .andExpect(jsonPath("$[0].studentId").value(studentId))
                .andExpect(jsonPath("$[0].totalScore").value(45))
                .andExpect(jsonPath("$[0].totalMaxScore").value(50))
                .andExpect(jsonPath("$[0].overallPercentage").value(90.00))
                .andExpect(jsonPath("$[0].subjects.length()").value(1))
                .andExpect(jsonPath("$[0].subjects[0].subjectName")
                        .value("Mathematics"))
                .andExpect(jsonPath("$[0].subjects[0].percentage")
                        .value(90.00))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long reportCardId = objectMapper.readTree(generated)
                .get(0).get("id").asLong();

        mockMvc.perform(patch(
                reportCardsUrl() + "/" + reportCardId + "/remarks")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "teacherRemark": "A very good performance.",
                            "headteacherRemark": "Keep working hard."
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teacherRemark")
                        .value("A very good performance."));

        mockMvc.perform(post(
                reportCardsUrl() + "/" + reportCardId + "/publish")
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.publishedAt").exists());

        mockMvc.perform(get(parentReportCardsUrl())
                .with(userJwt(parentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(reportCardId))
                .andExpect(jsonPath("$[0].status").value("PUBLISHED"))
                .andExpect(jsonPath("$[0].overallPercentage").value(90.00))
                .andExpect(jsonPath("$[0].teacherRemark")
                        .value("A very good performance."));

        mockMvc.perform(get(reportCardsUrl() + "/page")
                .with(userJwt(adminId))
                .param("termId", termId.toString())
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(reportCardId));

        mockMvc.perform(get(parentReportCardsUrl() + "/page")
                .with(userJwt(parentId))
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(reportCardId));

        mockMvc.perform(get(reportCardsUrl() + "/page")
                .with(userJwt(adminId))
                .param("termId", termId.toString())
                .param("page", "-1"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(parentReportCardsUrl() + "/page")
                .with(userJwt(parentId))
                .param("size", "0"))
                .andExpect(status().isBadRequest());

        // Change the underlying assessment score after publication.
        mockMvc.perform(put(
                assessmentsUrl() + "/" + assessmentId + "/scores/" + scoreId)
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "score": 40
                        }
                        """))
                .andExpect(status().isOk());

        // Regeneration must preserve the published snapshot.
        mockMvc.perform(post(
                reportCardsUrl() + "/generate")
                .with(userJwt(adminId))
                .param("termId", termId.toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].status").value("PUBLISHED"))
                .andExpect(jsonPath("$[0].overallPercentage").value(90.00))
                .andExpect(jsonPath("$[0].subjects[0].percentage")
                        .value(90.00));

        mockMvc.perform(get(
                parentReportCardsUrl() + "/" + reportCardId)
                .with(userJwt(parentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallPercentage").value(90.00))
                .andExpect(jsonPath("$.subjects[0].totalScore").value(45));

        mockMvc.perform(patch(
                reportCardsUrl() + "/" + reportCardId + "/remarks")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "teacherRemark": "Changed remark",
                            "headteacherRemark": "Changed headteacher remark"
                        }
                        """))
                .andExpect(status().isConflict());

        mockMvc.perform(post(
                reportCardsUrl() + "/" + reportCardId + "/publish")
                .with(userJwt(adminId)))
                .andExpect(status().isConflict());
    }

    @Test
    void parentCannotViewReportCardsForUnlinkedStudent()
            throws Exception {

        mockMvc.perform(get(parentReportCardsUrl())
                .with(userJwt(unrelatedParentId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotGenerateReportCards()
            throws Exception {

        mockMvc.perform(post(reportCardsUrl() + "/generate")
                .param("termId", termId.toString()))
                .andExpect(status().isUnauthorized());
    }

    private Long createAssessment() throws Exception {
        String response = mockMvc.perform(post(assessmentsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "classSubjectId": %d,
                            "title": "Mathematics Examination",
                            "description": "First term examination",
                            "assessmentType": "EXAM",
                            "assessmentDate": "2026-12-20",
                            "maxScore": 50
                        }
                        """.formatted(classSubjectId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).get("id").asLong();
    }

    private Long recordScore(Long assessmentId, int score)
            throws Exception {

        String response = mockMvc.perform(post(
                assessmentsUrl() + "/" + assessmentId + "/scores")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "records": [
                                {
                                    "enrollmentId": %d,
                                    "score": %d
                                }
                            ]
                        }
                        """.formatted(enrollmentId, score)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).get(0).get("id").asLong();
    }

    private Long createUser(String name, String email) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO users (
                    full_name, email, password_hash, enabled
                )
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
                INSERT INTO school_memberships (
                    user_id, school_id, role, status
                )
                VALUES (?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                userId,
                schoolId,
                role);
    }

    private String reportCardsUrl() {
        return "/api/schools/" + schoolId
                + "/classes/" + classId + "/report-cards";
    }

    private String parentReportCardsUrl() {
        return "/api/schools/" + schoolId
                + "/parent/students/" + studentId + "/report-cards";
    }

    private String assessmentsUrl() {
        return "/api/schools/" + schoolId
                + "/classes/" + classId + "/assessments";
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor
            userJwt(Long userId) {
        return jwt().jwt(token -> token.claim("userId", userId));
    }
}
