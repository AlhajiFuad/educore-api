
package com.educore.educore_api.dto;

import java.time.Instant;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Standard API error response")
public record ApiErrorResponse(

        @Schema(description = "Time the error occurred",
                example = "2026-12-26T10:30:00Z")
        Instant timestamp,

        @Schema(description = "HTTP status code",
                example = "404")
        int status,

        @Schema(description = "HTTP error description",
                example = "Not Found")
        String error,

        @Schema(description = "Details about the error",
                example = "School with ID 100 was not found")
        String message,

        @Schema(description = "Request path that caused the error",
                example = "/api/schools/100")
        String path,

        @Schema(description = "Field-specific validation errors")
        Map<String, String> validationErrors
) {
}
