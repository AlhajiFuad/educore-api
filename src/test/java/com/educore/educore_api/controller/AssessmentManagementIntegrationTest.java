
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
class AssessmentManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long schoolId;
    private Long adminId;
    private Long outsiderId;
    private Long academicYearId;
    private Long classId;
    private Long classSubjectId;
    private Long enrollmentId;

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
                "Assessment Academy",
                "assessment-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminId = createUser(
                "Assessment Administrator",
                "admin-" + suffix + "@example.com");

        createMembership(adminId, "SCHOOL_ADMIN");

        outsiderId = createUser(
                "Outside User",
                "outsider-" + suffix + "@example.com");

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
                "Test Student",
                "student-" + suffix + "@example.com");

        Long studentMembershipId = createMembership(
                studentUserId, "STUDENT");

        Long studentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_profiles (
                    membership_id, school_id, admission_number
                )
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                studentMembershipId,
                schoolId,
                "ADM-" + suffix.substring(0, 8));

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
    }

    @Test
    void administratorCanCreateListUpdateAndDeleteAssessment()
            throws Exception {

        Long assessmentId = createAssessment();

        mockMvc.perform(get(assessmentsUrl())
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Mathematics Test"))
                .andExpect(jsonPath("$[0].subjectName").value("Mathematics"));

        mockMvc.perform(put(assessmentsUrl() + "/" + assessmentId)
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "title": "Updated Mathematics Test",
                            "description": "Updated assessment",
                            "assessmentType": "EXAM",
                            "assessmentDate": "2026-12-20",
                            "maxScore": 100
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title")
                        .value("Updated Mathematics Test"))
                .andExpect(jsonPath("$.maxScore").value(100));

        mockMvc.perform(delete(assessmentsUrl() + "/" + assessmentId)
                .with(userJwt(adminId)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(assessmentsUrl())
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void administratorCanRecordRetrieveAndUpdateScores()
            throws Exception {

        Long assessmentId = createAssessment();

        String response = mockMvc.perform(
                post(assessmentsUrl() + "/" + assessmentId + "/scores")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "records": [
                                {
                                    "enrollmentId": %d,
                                    "score": 45
                                }
                            ]
                        }
                        """.formatted(enrollmentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].score").value(45))
                .andExpect(jsonPath("$[0].percentage").value(90.00))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long scoreId = new tools.jackson.databind.ObjectMapper()
                .readTree(response).get(0).get("id").asLong();

        mockMvc.perform(get(
                assessmentsUrl() + "/" + assessmentId + "/scores")
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].admissionNumber").exists())
                .andExpect(jsonPath("$[0].studentName").value("Test Student"));

        mockMvc.perform(put(
                assessmentsUrl() + "/" + assessmentId
                        + "/scores/" + scoreId)
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "score": 40
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(40))
                .andExpect(jsonPath("$.percentage").value(80.00));
    }

    @Test
    void gradingBandsAreAppliedToAssessmentScores()
            throws Exception {

        createGradingBand("A", 80, 100, "Excellent");

        Long assessmentId = createAssessment();

        mockMvc.perform(
                post(assessmentsUrl() + "/" + assessmentId + "/scores")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "records": [
                                {
                                    "enrollmentId": %d,
                                    "score": 45
                                }
                            ]
                        }
                        """.formatted(enrollmentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].percentage").value(90.00))
                .andExpect(jsonPath("$[0].grade").value("A"))
                .andExpect(jsonPath("$[0].remark").value("Excellent"));
    }

    @Test
    void duplicateStudentScoreIsRejected()
            throws Exception {

        Long assessmentId = createAssessment();

        String body = """
                {
                    "records": [
                        {
                            "enrollmentId": %d,
                            "score": 40
                        }
                    ]
                }
                """.formatted(enrollmentId);

        mockMvc.perform(post(
                assessmentsUrl() + "/" + assessmentId + "/scores")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post(
                assessmentsUrl() + "/" + assessmentId + "/scores")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void scoreCannotExceedAssessmentMaximum()
            throws Exception {

        Long assessmentId = createAssessment();

        mockMvc.perform(post(
                assessmentsUrl() + "/" + assessmentId + "/scores")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "records": [
                                {
                                    "enrollmentId": %d,
                                    "score": 101
                                }
                            ]
                        }
                        """.formatted(enrollmentId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void administratorCanCreateListUpdateAndDeleteGradingBand()
            throws Exception {

        String response = mockMvc.perform(post(gradingBandsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "grade": "A",
                            "minimumPercentage": 80,
                            "maximumPercentage": 100,
                            "remark": "Excellent"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.grade").value("A"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long bandId = new tools.jackson.databind.ObjectMapper()
                .readTree(response).get("id").asLong();

        mockMvc.perform(get(gradingBandsUrl())
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].grade").value("A"));

        mockMvc.perform(put(gradingBandsUrl() + "/" + bandId)
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "grade": "A1",
                            "minimumPercentage": 85,
                            "maximumPercentage": 100,
                            "remark": "Outstanding"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value("A1"))
                .andExpect(jsonPath("$.remark").value("Outstanding"));

        mockMvc.perform(delete(gradingBandsUrl() + "/" + bandId)
                .with(userJwt(adminId)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(gradingBandsUrl())
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void duplicateGradingBandGradeIsRejected()
            throws Exception {

        createGradingBand("A", 80, 100, "Excellent");

        mockMvc.perform(post(gradingBandsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "grade": "a",
                            "minimumPercentage": 70,
                            "maximumPercentage": 79.99,
                            "remark": "Very Good"
                        }
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void overlappingGradingBandsAreRejected()
            throws Exception {

        createGradingBand("A", 80, 100, "Excellent");

        mockMvc.perform(post(gradingBandsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "grade": "B",
                            "minimumPercentage": 70,
                            "maximumPercentage": 85,
                            "remark": "Very Good"
                        }
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void nonMemberCannotManageAssessments()
            throws Exception {

        mockMvc.perform(post(assessmentsUrl())
                .with(userJwt(outsiderId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assessmentBody()))
                .andExpect(status().isForbidden());
    }

    @Test
    void nonMemberCannotCreateGradingBands()
            throws Exception {

        mockMvc.perform(post(gradingBandsUrl())
                .with(userJwt(outsiderId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "grade": "A",
                            "minimumPercentage": 80,
                            "maximumPercentage": 100,
                            "remark": "Excellent"
                        }
                        """))
                .andExpect(status().isForbidden());
    }

    @Test
    void assessmentCannotBeCreatedWithSubjectFromAnotherClass()
            throws Exception {

        Long otherClassId = jdbcTemplate.queryForObject("""
                INSERT INTO school_classes (
                    school_id, academic_year_id, name, level, stream
                )
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                academicYearId,
                "Primary 2",
                "Primary",
                "A");

        Long otherSubjectId = jdbcTemplate.queryForObject("""
                INSERT INTO subjects (school_id, code, name)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                "SCI",
                "Science");

        Long otherAssignmentId = jdbcTemplate.queryForObject("""
                INSERT INTO class_subjects (school_class_id, subject_id)
                VALUES (?, ?)
                RETURNING id
                """,
                Long.class,
                otherClassId,
                otherSubjectId);

        mockMvc.perform(post(assessmentsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "classSubjectId": %d,
                            "title": "Invalid Assessment",
                            "description": "Wrong class",
                            "assessmentType": "QUIZ",
                            "assessmentDate": "2026-12-20",
                            "maxScore": 50
                        }
                        """.formatted(otherAssignmentId)))
                .andExpect(status().isNotFound());
    }


    @Test
    void paginatedAssessmentsReturnMetadataAndEnforceMaximumPageSize()
            throws Exception {

        createAssessment();
        createAssessment();

        mockMvc.perform(get(assessmentsUrl() + "/page")
                .param("page", "0")
                .param("size", "1")
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.number").value(0));

        mockMvc.perform(get(assessmentsUrl() + "/page")
                .param("page", "0")
                .param("size", "500")
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void paginatedAssessmentScoresReturnMetadataAndRequireClassAccess()
            throws Exception {

        Long assessmentId = createAssessment();

        mockMvc.perform(post(
                assessmentsUrl() + "/" + assessmentId + "/scores")
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "records": [
                                {
                                    "enrollmentId": %d,
                                    "score": 42
                                }
                            ]
                        }
                        """.formatted(enrollmentId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get(
                assessmentsUrl() + "/" + assessmentId + "/scores/page")
                .param("page", "0")
                .param("size", "1")
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.content[0].score").value(42));

        mockMvc.perform(get(
                assessmentsUrl() + "/" + assessmentId + "/scores/page")
                .with(userJwt(outsiderId)))
                .andExpect(status().isForbidden());
    }

    private Long createAssessment() throws Exception {
        String response = mockMvc.perform(post(assessmentsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assessmentBody()))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return new tools.jackson.databind.ObjectMapper()
                .readTree(response).get("id").asLong();
    }

    private String assessmentBody() {
        return """
                {
                    "classSubjectId": %d,
                    "title": "Mathematics Test",
                    "description": "End of term mathematics test",
                    "assessmentType": "CLASS_TEST",
                    "assessmentDate": "2026-12-20",
                    "maxScore": 50
                }
                """.formatted(classSubjectId);
    }

    private void createGradingBand(
            String grade,
            int minimum,
            int maximum,
            String remark) throws Exception {

        mockMvc.perform(post(gradingBandsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "grade": "%s",
                            "minimumPercentage": %d,
                            "maximumPercentage": %d,
                            "remark": "%s"
                        }
                        """.formatted(grade, minimum, maximum, remark)))
                .andExpect(status().isCreated());
    }

    private Long createUser(String fullName, String email) {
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

    private String assessmentsUrl() {
        return "/api/schools/" + schoolId
                + "/classes/" + classId + "/assessments";
    }

    private String gradingBandsUrl() {
        return "/api/schools/" + schoolId + "/grading-bands";
    }

    private RequestPostProcessor userJwt(Long userId) {
        return jwt().jwt(token -> token.claim("userId", userId));
    }
}
