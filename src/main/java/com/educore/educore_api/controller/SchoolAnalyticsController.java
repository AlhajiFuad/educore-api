package com.educore.educore_api.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.SchoolAnalyticsService;

@RestController
@RequestMapping("/api/schools/{schoolId}/analytics")
public class SchoolAnalyticsController {

    private final SchoolAnalyticsService service;

    public SchoolAnalyticsController(SchoolAnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    public SchoolAnalyticsOverviewResponse getOverview(
            @PathVariable Long schoolId,
            @RequestParam(required = false) Long academicYearId,
            @AuthenticationPrincipal Jwt jwt) {
        return service.getOverview(
                schoolId, userId(jwt), isPlatformAdmin(jwt), academicYearId);
    }

    @GetMapping("/attendance")
    public List<ClassAttendanceAnalyticsResponse> getAttendance(
            @PathVariable Long schoolId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal Jwt jwt) {
        return service.getAttendance(
                schoolId, userId(jwt), isPlatformAdmin(jwt), from, to);
    }

    @GetMapping("/academic-performance")
    public List<SubjectPerformanceAnalyticsResponse> getAcademicPerformance(
            @PathVariable Long schoolId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal Jwt jwt) {
        return service.getAcademicPerformance(
                schoolId, userId(jwt), isPlatformAdmin(jwt), from, to);
    }

    @GetMapping("/financial-summary")
    public FinancialReportSummaryResponse getFinancialSummary(
            @PathVariable Long schoolId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal Jwt jwt) {
        return service.getFinancialSummary(
                schoolId, userId(jwt), isPlatformAdmin(jwt),
                academicYearId, classId, from, to);
    }

    private Long userId(Jwt jwt) {
        Object id = jwt.getClaim("userId");
        if (!(id instanceof Number)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "Authenticated user ID is missing.");
        }
        return ((Number) id).longValue();
    }

    private boolean isPlatformAdmin(Jwt jwt) {
        return "PLATFORM_ADMIN".equals(jwt.getClaimAsString("platformRole"));
    }
}
