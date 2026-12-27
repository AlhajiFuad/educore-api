package com.educore.educore_api.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import com.educore.educore_api.entity.User;

@Service
public class JwtService {

        private final JwtEncoder jwtEncoder;
        private final long accessTokenExpirationMinutes;

        public JwtService(
                        JwtEncoder jwtEncoder,
                        @Value("${educore.security.jwt.access-token-expiration-minutes}") long accessTokenExpirationMinutes) {
                this.jwtEncoder = jwtEncoder;
                this.accessTokenExpirationMinutes = accessTokenExpirationMinutes;
        }

        public String generateAccessToken(User user) {

                Instant now = Instant.now();

                JwtClaimsSet.Builder claimsBuilder = JwtClaimsSet.builder()
                                .issuer("educore-api")
                                .issuedAt(now)
                                .expiresAt(
                                                now.plus(
                                                                accessTokenExpirationMinutes,
                                                                ChronoUnit.MINUTES))
                                .subject(user.getEmail())
                                .claim("userId", user.getId());

                if (user.getPlatformRole() != null) {
                        claimsBuilder.claim(
                                        "platformRole",
                                        user.getPlatformRole().name());
                }

                JwtClaimsSet claims = claimsBuilder.build();

                JwsHeader header = JwsHeader
                                .with(MacAlgorithm.HS256)
                                .build();

                return jwtEncoder.encode(
                                JwtEncoderParameters.from(header, claims)).getTokenValue();
        }
}