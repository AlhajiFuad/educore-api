package com.educore.educore_api.dto;

import java.util.List;

public record ParentFeeAssignmentResponse(
        StudentFeeAssignmentResponse assignment,
        FeeBalanceResponse balance,
        List<FeePaymentResponse> payments
) {}
