package com.educore.educore_api.dto;

public record ParentFeeAssignmentSummaryResponse(
        StudentFeeAssignmentResponse assignment,
        FeeBalanceResponse balance
) {}
