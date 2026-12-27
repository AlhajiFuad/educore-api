package com.educore.educore_api.service;

import java.time.Instant;

import com.educore.educore_api.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.mockito.ArgumentCaptor;

class JwtServiceTest {

    private JwtEncoder jwtEncoder;
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtEncoder = mock(JwtEncoder.class);
        jwtService = new JwtService(jwtEncoder, 15);

        Instant now = Instant.now();

        Jwt encodedJwt = Jwt.withTokenValue("test-access-token")
                .header("alg", "HS256")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .subject("teacher@example.com")
                .build();

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(encodedJwt);
    }

    @Test
    void generateAccessTokenShouldIncludeUserClaims() {

        User user = new User(
                "Test Teacher",
                "teacher@example.com",
                "hashed-password",
                null);

        ReflectionTestUtils.setField(user, "id", 42L);

        String token = jwtService.generateAccessToken(user);

        assertEquals("test-access-token", token);

        ArgumentCaptor<JwtEncoderParameters> captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);

        verify(jwtEncoder).encode(captor.capture());

        JwtClaimsSet claims = captor.getValue().getClaims();

        assertEquals("educore-api", claims.getIssuer().toString());
        assertEquals("teacher@example.com", claims.getSubject());
        assertEquals(
                42L,
                ((Number) claims.getClaim("userId")).longValue());
        assertNull(claims.getClaim("platformRole"));

        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiresAt());

        assertEquals(
                900,
                claims.getExpiresAt().getEpochSecond()
                        - claims.getIssuedAt().getEpochSecond());
    }
}
