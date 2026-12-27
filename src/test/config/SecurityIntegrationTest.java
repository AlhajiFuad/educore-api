package com.educore.educore_api.config;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void protectedEndpointShouldRejectRequestWithoutToken() throws Exception {

        mockMvc.perform(get("/api/schools"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointShouldAcceptValidJwt() throws Exception {

        String token = generateTestToken();

        mockMvc.perform(
                get("/api/schools")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + token
                        )
                        .accept(MediaType.APPLICATION_JSON)
        ).andExpect(status().isOk());
    }

    @Test
    void passwordEncoderShouldHashAndVerifyPasswords() {

        String rawPassword = "StrongPassword123!";
        String encodedPassword = passwordEncoder.encode(rawPassword);

        org.junit.jupiter.api.Assertions.assertNotEquals(
                rawPassword,
                encodedPassword
        );

        org.junit.jupiter.api.Assertions.assertTrue(
                passwordEncoder.matches(rawPassword, encodedPassword)
        );

        org.junit.jupiter.api.Assertions.assertFalse(
                passwordEncoder.matches("WrongPassword123!", encodedPassword)
        );
    }

    private String generateTestToken() {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("educore-api")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .subject("test@example.com")
                .claim("userId", 1L)
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }
}