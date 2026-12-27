package com.educore.educore_api.dto;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInMinutes,
        Long userId,
        String fullName,
        String email,
        String platformRole
) {
}