package com.educore.educore_api.dto;

import java.util.List;

public record ParentStudentFeesResponse(
        Long studentId,
        String admissionNumber,
        List<ParentFeeAssignmentResponse> feeAssignments
) {}
