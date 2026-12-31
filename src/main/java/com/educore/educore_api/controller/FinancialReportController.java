package com.educore.educore_api.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.FinancialReportService;

@RestController
@RequestMapping("/api/schools/{schoolId}/financial-reports")
public class FinancialReportController {

    private final FinancialReportService service;

    public FinancialReportController(FinancialReportService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public FinancialReportSummaryResponse getSummary(
            @PathVariable Long schoolId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getSummary(
                schoolId, userId(jwt), isPlatformAdmin(jwt),
                academicYearId, classId, from, to);
    }

    @GetMapping("/payment-methods")
    public List<PaymentMethodSummaryResponse> getPaymentMethods(
            @PathVariable Long schoolId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getPaymentMethodSummary(
                schoolId, userId(jwt), isPlatformAdmin(jwt),
                academicYearId, classId, from, to);
    }

    @GetMapping("/classes")
    public List<ClassFeeSummaryResponse> getClassSummary(
            @PathVariable Long schoolId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getClassSummary(
                schoolId, userId(jwt), isPlatformAdmin(jwt),
                academicYearId, from, to);
    }

    @GetMapping("/classes/page")
    public Page<ClassFeeSummaryResponse> getClassSummaryPage(
            @PathVariable Long schoolId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getClassSummaryPage(
                schoolId, userId(jwt), isPlatformAdmin(jwt),
                academicYearId, from, to, pageable);
    }

    @GetMapping("/students/outstanding")
    public List<StudentOutstandingResponse> getStudentOutstanding(
            @PathVariable Long schoolId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long classId,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getStudentOutstandingBalances(
                schoolId, userId(jwt), isPlatformAdmin(jwt),
                academicYearId, classId);
    }

    @GetMapping("/overdue")
    public List<OverdueFeeResponse> getOverdueFees(
            @PathVariable Long schoolId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getOverdueFees(
                schoolId,
                userId(jwt),
                isPlatformAdmin(jwt),
                academicYearId,
                classId,
                asOf);
    }

    @GetMapping("/students/outstanding/page")
    public Page<StudentOutstandingResponse> getStudentOutstandingPage(
            @PathVariable Long schoolId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long classId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getStudentOutstandingBalancesPage(
                schoolId, userId(jwt), isPlatformAdmin(jwt),
                academicYearId, classId, pageable);
    }

    @GetMapping("/overdue/page")
    public Page<OverdueFeeResponse> getOverdueFeesPage(
            @PathVariable Long schoolId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getOverdueFeesPage(
                schoolId, userId(jwt), isPlatformAdmin(jwt),
                academicYearId, classId, asOf, pageable);
    }

    private Long userId(Jwt jwt) {
        return jwt.getClaim("userId");
    }

    private boolean isPlatformAdmin(Jwt jwt) {
        return "PLATFORM_ADMIN".equals(
                jwt.getClaimAsString("platformRole"));
    }
}