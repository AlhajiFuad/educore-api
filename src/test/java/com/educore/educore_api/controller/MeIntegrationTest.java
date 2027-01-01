package com.educore.educore_api.controller;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long userId;
    private Long schoolId;
    private String userEmail;
    private String schoolEmail;

    @BeforeEach
    void setUp() {

        userEmail = uniqueEmail("me-user");
        schoolEmail = uniqueEmail("me-school");

        userId = jdbcTemplate.queryForObject("""
                INSERT INTO users (
                    full_name, email, password_hash, enabled
                )
                VALUES (?, ?, ?, true)
                RETURNING id
                """,
                Long.class,
                "Invitation Test User",
                userEmail,
                "test-password-hash");

        schoolId = createSchool(
                "Invitation Test Academy",
                schoolEmail);

        createMembership(userId, schoolId, "TEACHER", "INVITED");
    }

    @AfterEach
    void cleanUp() {

        jdbcTemplate.update("""
                DELETE FROM school_memberships
                WHERE user_id = ?
                """, userId);

        jdbcTemplate.update("""
                DELETE FROM school_memberships
                WHERE school_id = ?
                """, schoolId);

        jdbcTemplate.update("""
                DELETE FROM refresh_tokens
                WHERE user_id = ?
                """, userId);

        jdbcTemplate.update(
                "DELETE FROM schools WHERE id = ?",
                schoolId);

        jdbcTemplate.update(
                "DELETE FROM users WHERE id = ?",
                userId);
    }

    @Test
    void userCanViewOwnPendingInvitations() throws Exception {

        mockMvc.perform(get("/api/me/invitations")
                .with(userJwt(userId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].schoolId").value(schoolId))
            .andExpect(jsonPath("$[0].schoolName")
                    .value("Invitation Test Academy"))
            .andExpect(jsonPath("$[0].role").value("TEACHER"))
            .andExpect(jsonPath("$[0].status").value("INVITED"));
    }

    @Test
    void userCanViewPaginatedPendingInvitations() throws Exception {

        mockMvc.perform(get("/api/me/invitations/page")
                .param("page", "0")
                .param("size", "1")
                .with(userJwt(userId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].schoolId").value(schoolId))
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.totalPages").value(1))
            .andExpect(jsonPath("$.size").value(1));
    }

    @Test
    void invitationPaginationCapsPageSizeAtOneHundred() throws Exception {

        mockMvc.perform(get("/api/me/invitations/page")
                .param("page", "0")
                .param("size", "500")
                .with(userJwt(userId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void invitationPaginationRejectsNegativePage() throws Exception {

        mockMvc.perform(get("/api/me/invitations/page")
                .param("page", "-1")
                .with(userJwt(userId)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void userCannotSeeAnotherUsersInvitations() throws Exception {

        Long anotherUserId = createUser(
                "Another User",
                uniqueEmail("another-user"));

        try {
            mockMvc.perform(get("/api/me/invitations")
                    .with(userJwt(anotherUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM school_memberships WHERE user_id = ?",
                    anotherUserId);

            jdbcTemplate.update(
                    "DELETE FROM refresh_tokens WHERE user_id = ?",
                    anotherUserId);

            jdbcTemplate.update(
                    "DELETE FROM users WHERE id = ?",
                    anotherUserId);
        }
    }

    @Test
    void acceptedMembershipDoesNotAppearAsPendingInvitation()
            throws Exception {

        jdbcTemplate.update("""
                UPDATE school_memberships
                SET status = 'ACTIVE'
                WHERE user_id = ? AND school_id = ?
                """,
                userId,
                schoolId);

        mockMvc.perform(get("/api/me/invitations")
                .with(userJwt(userId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void suspendedMembershipDoesNotAppearAsPendingInvitation()
            throws Exception {

        jdbcTemplate.update("""
                UPDATE school_memberships
                SET status = 'SUSPENDED'
                WHERE user_id = ? AND school_id = ?
                """,
                userId,
                schoolId);

        mockMvc.perform(get("/api/me/invitations")
                .with(userJwt(userId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void unauthenticatedUserCannotViewInvitations() throws Exception {

        mockMvc.perform(get("/api/me/invitations"))
            .andExpect(status().isUnauthorized());
    }

    private Long createSchool(String name, String email) {

        return jdbcTemplate.queryForObject("""
                INSERT INTO schools (
                    name, email, onboarding_status
                )
                VALUES (?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                name,
                email);
    }

    private Long createUser(String name, String email) {

        return jdbcTemplate.queryForObject("""
                INSERT INTO users (
                    full_name, email, password_hash, enabled
                )
                VALUES (?, ?, ?, true)
                RETURNING id
                """,
                Long.class,
                name,
                email,
                "test-password-hash");
    }

    private void createMembership(
            Long userId,
            Long schoolId,
            String role,
            String membershipStatus) {

        jdbcTemplate.update("""
                INSERT INTO school_memberships (
                    user_id, school_id, role, status
                )
                VALUES (?, ?, ?, ?)
                """,
                userId,
                schoolId,
                role,
                membershipStatus);
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.com";
    }

    private org.springframework.test.web.servlet.request
            .RequestPostProcessor userJwt(Long id) {

        return jwt().jwt(token -> token
                .claim("userId", id)
                .subject(id.toString()));
    }
}