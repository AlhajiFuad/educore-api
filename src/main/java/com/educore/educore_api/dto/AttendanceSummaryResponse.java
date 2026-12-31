package com.educore.educore_api.dto;

import java.math.BigDecimal;

public record AttendanceSummaryResponse(
        long totalRecords,
        long present,
        long absent,
        long late,
        long excused,
        long attended,
        BigDecimal attendancePercentage) {
}
