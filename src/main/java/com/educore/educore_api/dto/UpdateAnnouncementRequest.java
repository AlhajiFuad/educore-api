package com.educore.educore_api.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.*;

public record UpdateAnnouncementRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 10000) String content,
        LocalDateTime publishAt,
        LocalDateTime expiresAt
) {}