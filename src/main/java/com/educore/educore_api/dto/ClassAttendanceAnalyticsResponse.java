package com.educore.educore_api.dto;

import java.math.BigDecimal;

public record ClassAttendanceAnalyticsResponse(
        Long classId,
        String className,
        long totalRecords,
        long present,
        long absent,
        long late,
        long excused,
        long attended,
        BigDecimal attendancePercentage) {
}
