
package com.educore.educore_api.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SchoolOnboardingSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String submittedSchoolEmail;

    @AfterEach
    void cleanUp() {

        if (submittedSchoolEmail == null) {
            return;
        }

        jdbcTemplate.update("""
            DELETE FROM school_onboarding_applications
            WHERE school_id IN (
                SELECT id FROM schools WHERE email = ?
            )
            """, submittedSchoolEmail);

        jdbcTemplate.update(
            "DELETE FROM schools WHERE email = ?",
            submittedSchoolEmail
        );
    }

    @Test
    void publicUserShouldBeAbleToSubmitApplication() throws Exception {

        submittedSchoolEmail =
            "school-" + java.util.UUID.randomUUID() + "@example.com";

        String adminEmail =
            "admin-" + java.util.UUID.randomUUID() + "@example.com";

        String requestBody = """
            {
                "name": "Test Academy",
                "email": "%s",
                "phoneNumber": "0551234567",
                "address": "Accra",
                "region": "Greater Accra",
                "town": "Accra",
                "adminFullName": "Test Administrator",
                "adminEmail": "%s"
            }
            """.formatted(submittedSchoolEmail, adminEmail);

        mockMvc.perform(post("/api/onboarding/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isCreated());
    }

    @Test
    void unauthenticatedUserShouldNotViewApplications() throws Exception {

        mockMvc.perform(get("/api/onboarding/applications"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void nonPlatformAdminShouldNotViewApplications() throws Exception {

        mockMvc.perform(get("/api/onboarding/applications")
                .with(jwt().authorities(
                    new SimpleGrantedAuthority("ROLE_TEACHER")
                )))
            .andExpect(status().isForbidden());
    }

    @Test
    void platformAdminShouldViewApplications() throws Exception {

        mockMvc.perform(get("/api/onboarding/applications")
                .with(jwt().jwt(jwt -> jwt.claim(
                    "platformRole", "PLATFORM_ADMIN"))
                    .authorities(
                        new SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN")
                    )))
            .andExpect(status().isOk());
    }
}
