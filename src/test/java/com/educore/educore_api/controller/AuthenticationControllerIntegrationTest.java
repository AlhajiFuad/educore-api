package com.educore.educore_api.controller;

import com.educore.educore_api.entity.User;
import com.educore.educore_api.repository.UserRepository;

import tools.jackson.databind.ObjectMapper;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.util.JsonPathExpectationsHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.util.JsonPathExpectationsHelper;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthenticationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void loginShouldReturnAccessTokenForValidCredentials() throws Exception {

        createUser(
                "Test Teacher",
                "teacher@example.com",
                "StrongPassword123!",
                true);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "teacher@example.com",
                            "password": "StrongPassword123!"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInMinutes").value(15))
                .andExpect(jsonPath("$.fullName").value("Test Teacher"))
                .andExpect(jsonPath("$.email").value("teacher@example.com"))
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.userId").isNumber());
    }

    @Test
    void loginShouldAcceptEmailRegardlessOfCase() throws Exception {

        createUser(
                "Test Teacher",
                "teacher@example.com",
                "StrongPassword123!",
                true);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "TEACHER@EXAMPLE.COM",
                            "password": "StrongPassword123!"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void loginShouldRejectIncorrectPassword() throws Exception {

        createUser(
                "Test Teacher",
                "teacher@example.com",
                "StrongPassword123!",
                true);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "teacher@example.com",
                            "password": "WrongPassword123!"
                        }
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Invalid email or password."));
    }

    @Test
    void loginShouldRejectUnknownEmail() throws Exception {

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "unknown@example.com",
                            "password": "StrongPassword123!"
                        }
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Invalid email or password."));
    }

    @Test
    void loginShouldRejectDisabledAccount() throws Exception {

        createUser(
                "Disabled Teacher",
                "disabled@example.com",
                "StrongPassword123!",
                false);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "disabled@example.com",
                            "password": "StrongPassword123!"
                        }
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Invalid email or password."));
    }

    @Test
    void loginShouldRejectInvalidRequestData() throws Exception {

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "not-an-email",
                            "password": ""
                        }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Validation failed. Please check your input."));
    }

    private User createUser(
            String fullName,
            String email,
            String rawPassword,
            boolean enabled) {

        User user = new User(
                fullName,
                email,
                passwordEncoder.encode(rawPassword),
                null);

        user.setEnabled(enabled);

        return userRepository.saveAndFlush(user);
    }

    @Test
    void refreshShouldRotateRefreshToken() throws Exception {

        createUser(
                "Test Teacher",
                "teacher@example.com",
                "StrongPassword123!",
                true);

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "teacher@example.com",
                            "password": "StrongPassword123!"
                        }
                        """))
                .andExpect(status().isOk())
                .andReturn();

        String originalRefreshToken = extractRefreshToken(loginResult);

        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + originalRefreshToken + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        String replacementRefreshToken = extractRefreshToken(refreshResult);

        org.junit.jupiter.api.Assertions.assertNotEquals(
                originalRefreshToken,
                replacementRefreshToken);

        // The original token must no longer work.
        mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + originalRefreshToken + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutShouldRevokeRefreshToken() throws Exception {

        createUser(
                "Test Teacher",
                "teacher@example.com",
                "StrongPassword123!",
                true);

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "teacher@example.com",
                            "password": "StrongPassword123!"
                        }
                        """))
                .andExpect(status().isOk())
                .andReturn();

        String refreshToken = extractRefreshToken(loginResult);

        mockMvc.perform(post("/api/auth/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    private String extractRefreshToken(MvcResult result) throws Exception {

        return new JsonPathExpectationsHelper("$.refreshToken")
                .evaluateJsonPath(
                        result.getResponse().getContentAsString(),
                        String.class);
    }
}