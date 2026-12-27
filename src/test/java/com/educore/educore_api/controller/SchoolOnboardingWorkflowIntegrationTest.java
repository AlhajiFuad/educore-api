
package com.educore.educore_api.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.JsonNode;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SchoolOnboardingWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private Long reviewerId;
    private String reviewerEmail;

    private final List<String> schoolEmails = new ArrayList<>();
    private final List<String> userEmails = new ArrayList<>();

    @BeforeEach
    void setUp() {

        reviewerEmail = "reviewer-" + UUID.randomUUID() + "@example.com";
        userEmails.add(reviewerEmail);

        reviewerId = jdbcTemplate.queryForObject("""
            INSERT INTO users (
                full_name,
                email,
                password_hash,
                platform_role,
                enabled
            )
            VALUES (?, ?, ?, 'PLATFORM_ADMIN', TRUE)
            RETURNING id
            """,
            Long.class,
            "Test Platform Administrator",
            reviewerEmail,
            passwordEncoder.encode("ReviewerPassword123")
        );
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

            jdbcTemplate.update("""
                DELETE FROM school_onboarding_applications
                WHERE school_id = (
                    SELECT id FROM schools WHERE email = ?
                )
                """, email);

            jdbcTemplate.update(
                "DELETE FROM schools WHERE email = ?",
                email
            );
        }

        for (String email : userEmails) {

            jdbcTemplate.update("""
                DELETE FROM school_memberships
                WHERE user_id = (
                    SELECT id FROM users WHERE email = ?
                )
                """, email);

            jdbcTemplate.update("""
                DELETE FROM refresh_tokens
                WHERE user_id = (
                    SELECT id FROM users WHERE email = ?
                )
                """, email);

            jdbcTemplate.update(
                "DELETE FROM users WHERE email = ?",
                email
            );
        }

        schoolEmails.clear();
        userEmails.clear();
    }

    @Test
    void shouldApproveApplicationAndCreateAdministrator() throws Exception {

        String schoolEmail = createSchoolEmail();
        String adminEmail = createAdminEmail();

        Long applicationId = submitApplication(schoolEmail, adminEmail);

        String initialPassword = "StrongAdminPassword123";

        mockMvc.perform(post(
                "/api/onboarding/applications/{id}/approve",
                applicationId
            )
                .with(platformAdminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "initialPassword": "%s"
                    }
                    """.formatted(initialPassword)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.school.onboardingStatus")
                .value("ACTIVE"))
            .andExpect(jsonPath("$.adminEmail").value(adminEmail))
            .andExpect(jsonPath("$.reviewedAt").isNotEmpty());

        Long schoolId = findSchoolId(schoolEmail);
        Long adminId = findUserId(adminEmail);

        assertNotNull(adminId);

        String storedPassword = jdbcTemplate.queryForObject(
            "SELECT password_hash FROM users WHERE id = ?",
            String.class,
            adminId
        );

        assertTrue(passwordEncoder.matches(
            initialPassword,
            storedPassword
        ));

        assertEquals(1, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM school_memberships
            WHERE user_id = ?
              AND school_id = ?
              AND role = 'SCHOOL_ADMIN'
              AND status = 'ACTIVE'
            """,
            Integer.class,
            adminId,
            schoolId
        ));

        assertEquals(1, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM schools
            WHERE id = ?
              AND onboarding_status = 'ACTIVE'
              AND approved_by = ?
              AND approved_at IS NOT NULL
            """,
            Integer.class,
            schoolId,
            reviewerId
        ));

        assertEquals(1, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM school_onboarding_applications
            WHERE id = ?
              AND reviewed_by = ?
              AND reviewed_at IS NOT NULL
            """,
            Integer.class,
            applicationId,
            reviewerId
        ));
    }

    @Test
    void shouldReuseExistingAdministratorAccount() throws Exception {

        String schoolEmail = createSchoolEmail();
        String adminEmail = createAdminEmail();

        String existingPassword = "ExistingPassword123";

        userEmails.add(adminEmail);

        Long existingUserId = jdbcTemplate.queryForObject("""
            INSERT INTO users (
                full_name,
                email,
                password_hash,
                enabled
            )
            VALUES (?, ?, ?, TRUE)
            RETURNING id
            """,
            Long.class,
            "Existing Administrator",
            adminEmail,
            passwordEncoder.encode(existingPassword)
        );

        Long applicationId = submitApplication(schoolEmail, adminEmail);

        mockMvc.perform(post(
                "/api/onboarding/applications/{id}/approve",
                applicationId
            )
                .with(platformAdminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.school.onboardingStatus")
                .value("ACTIVE"));

        Long schoolId = findSchoolId(schoolEmail);

        assertEquals(1, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM users
            WHERE email = ?
            """,
            Integer.class,
            adminEmail
        ));

        String storedPassword = jdbcTemplate.queryForObject(
            "SELECT password_hash FROM users WHERE id = ?",
            String.class,
            existingUserId
        );

        assertTrue(passwordEncoder.matches(
            existingPassword,
            storedPassword
        ));

        assertEquals(1, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM school_memberships
            WHERE user_id = ?
              AND school_id = ?
              AND role = 'SCHOOL_ADMIN'
              AND status = 'ACTIVE'
            """,
            Integer.class,
            existingUserId,
            schoolId
        ));
    }

    @Test
    void shouldRejectApplicationAndRecordReason() throws Exception {

        String schoolEmail = createSchoolEmail();
        String adminEmail = createAdminEmail();

        Long applicationId = submitApplication(schoolEmail, adminEmail);

        String reason = "School registration documents require correction.";

        mockMvc.perform(post(
                "/api/onboarding/applications/{id}/reject",
                applicationId
            )
                .with(platformAdminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "reason": "%s"
                    }
                    """.formatted(reason)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.school.onboardingStatus")
                .value("REJECTED"))
            .andExpect(jsonPath("$.rejectionReason").value(reason))
            .andExpect(jsonPath("$.reviewedAt").isNotEmpty());

        Long schoolId = findSchoolId(schoolEmail);

        assertEquals(1, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM schools
            WHERE id = ?
              AND onboarding_status = 'REJECTED'
            """,
            Integer.class,
            schoolId
        ));

        assertEquals(1, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM school_onboarding_applications
            WHERE id = ?
              AND reviewed_by = ?
              AND rejection_reason = ?
              AND reviewed_at IS NOT NULL
            """,
            Integer.class,
            applicationId,
            reviewerId,
            reason
        ));

        assertEquals(0, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM users
            WHERE email = ?
            """,
            Integer.class,
            adminEmail
        ));
    }

    @Test
    void shouldNotAllowApplicationToBeReviewedTwice() throws Exception {

        String schoolEmail = createSchoolEmail();
        String adminEmail = createAdminEmail();

        Long applicationId = submitApplication(schoolEmail, adminEmail);

        mockMvc.perform(post(
                "/api/onboarding/applications/{id}/reject",
                applicationId
            )
                .with(platformAdminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "reason": "Application rejected for testing."
                    }
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(post(
                "/api/onboarding/applications/{id}/approve",
                applicationId
            )
                .with(platformAdminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "initialPassword": "StrongAdminPassword123"
                    }
                    """))
            .andExpect(status().isConflict());

        assertEquals(0, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM users
            WHERE email = ?
            """,
            Integer.class,
            adminEmail
        ));
    }

    @Test
    void shouldRequireInitialPasswordForNewAdministrator() throws Exception {

        String schoolEmail = createSchoolEmail();
        String adminEmail = createAdminEmail();

        Long applicationId = submitApplication(schoolEmail, adminEmail);

        mockMvc.perform(post(
                "/api/onboarding/applications/{id}/approve",
                applicationId
            )
                .with(platformAdminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest());

        Long schoolId = findSchoolId(schoolEmail);

        assertEquals(1, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM schools
            WHERE id = ?
              AND onboarding_status = 'PENDING'
            """,
            Integer.class,
            schoolId
        ));

        assertEquals(0, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM users
            WHERE email = ?
            """,
            Integer.class,
            adminEmail
        ));

        assertEquals(0, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM school_memberships
            WHERE school_id = ?
            """,
            Integer.class,
            schoolId
        ));
    }

    @Test
    void shouldNotApproveApplicationForDisabledAdministrator() throws Exception {

        String schoolEmail = createSchoolEmail();
        String adminEmail = createAdminEmail();

        userEmails.add(adminEmail);

        jdbcTemplate.update("""
            INSERT INTO users (
                full_name,
                email,
                password_hash,
                enabled
            )
            VALUES (?, ?, ?, FALSE)
            """,
            "Disabled Administrator",
            adminEmail,
            passwordEncoder.encode("DisabledPassword123")
        );

        Long applicationId = submitApplication(schoolEmail, adminEmail);

        mockMvc.perform(post(
                "/api/onboarding/applications/{id}/approve",
                applicationId
            )
                .with(platformAdminJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isConflict());

        Long schoolId = findSchoolId(schoolEmail);

        assertEquals(1, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM schools
            WHERE id = ?
              AND onboarding_status = 'PENDING'
            """,
            Integer.class,
            schoolId
        ));

        assertEquals(0, jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM school_memberships
            WHERE school_id = ?
            """,
            Integer.class,
            schoolId
        ));
    }

    private Long submitApplication(
            String schoolEmail,
            String adminEmail) throws Exception {

        String requestBody = """
            {
                "name": "Workflow Test Academy",
                "email": "%s",
                "phoneNumber": "0551234567",
                "address": "Accra",
                "region": "Greater Accra",
                "town": "Accra",
                "adminFullName": "Workflow Administrator",
                "adminEmail": "%s"
            }
            """.formatted(schoolEmail, adminEmail);

        MvcResult result = mockMvc.perform(
                post("/api/onboarding/applications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode response = objectMapper.readTree(
            result.getResponse().getContentAsString()
        );

        return response.get("id").asLong();
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor
            platformAdminJwt() {

        return jwt()
            .jwt(token -> token
                .claim("userId", reviewerId)
                .claim("platformRole", "PLATFORM_ADMIN"))
            .authorities(
                new SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN")
            );
    }

    private String createSchoolEmail() {
        String email = "school-" + UUID.randomUUID() + "@example.com";
        schoolEmails.add(email);
        return email;
    }

    private String createAdminEmail() {
        String email = "admin-" + UUID.randomUUID() + "@example.com";
        userEmails.add(email);
        return email;
    }

    private Long findSchoolId(String email) {
        return jdbcTemplate.queryForObject(
            "SELECT id FROM schools WHERE email = ?",
            Long.class,
            email
        );
    }

    private Long findUserId(String email) {
        return jdbcTemplate.queryForObject(
            "SELECT id FROM users WHERE email = ?",
            Long.class,
            email
        );
    }
}

