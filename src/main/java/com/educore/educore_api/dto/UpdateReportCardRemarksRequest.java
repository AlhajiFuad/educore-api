package com.educore.educore_api.dto;

import jakarta.validation.constraints.Size;

public record UpdateReportCardRemarksRequest(
        @Size(max = 1000, message = "Teacher remark must not exceed 1000 characters")
        String teacherRemark,

        @Size(max = 1000, message = "Headteacher remark must not exceed 1000 characters")
        String headteacherRemark
) {
}
