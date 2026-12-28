
package com.educore.educore_api.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record BulkAssessmentScoresRequest(
        @NotEmpty List<@Valid AssessmentScoreItemRequest> records
) {}
