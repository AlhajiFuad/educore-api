package com.educore.educore_api.service;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.educore.educore_api.dto.LoginRequest;
import com.educore.educore_api.dto.LoginResponse;
import com.educore.educore_api.entity.User;
import com.educore.educore_api.exception.InvalidCredentialsException;
import com.educore.educore_api.repository.UserRepository;

@Service
public class AuthenticationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final long accessTokenExpirationMinutes;

    public AuthenticationService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            @Value("${educore.security.jwt.access-token-expiration-minutes}")
            long accessTokenExpirationMinutes
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.accessTokenExpirationMinutes = accessTokenExpirationMinutes;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {

        String normalizedEmail = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(InvalidCredentialsException::new);

        if (!user.isEnabled()) {
            throw new InvalidCredentialsException();
        }

        if (!passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        )) {
            throw new InvalidCredentialsException();
        }

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.create(user);

        return buildLoginResponse(user, accessToken, refreshToken);
    }

    @Transactional
    public LoginResponse refresh(String rawRefreshToken) {

        RefreshTokenService.RotatedRefreshToken rotatedToken =
                refreshTokenService.rotate(rawRefreshToken);

        User user = rotatedToken.user();

        String accessToken = jwtService.generateAccessToken(user);

        return buildLoginResponse(
                user,
                accessToken,
                rotatedToken.refreshToken()
        );
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    private LoginResponse buildLoginResponse(
            User user,
            String accessToken,
            String refreshToken
    ) {

        return new LoginResponse(
                accessToken,
                refreshToken,
                "Bearer",
                accessTokenExpirationMinutes,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPlatformRole() == null
                        ? null
                        : user.getPlatformRole().name()
        );
    }
}