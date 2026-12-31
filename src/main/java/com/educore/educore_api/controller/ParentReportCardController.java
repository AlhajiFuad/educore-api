package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.ReportCardResponse;
import com.educore.educore_api.service.ReportCardService;

@RestController
@RequestMapping("/api/schools/{schoolId}/parent/students/{studentId}/report-cards")
public class ParentReportCardController {

    private final ReportCardService reportCardService;

    public ParentReportCardController(ReportCardService reportCardService) {
        this.reportCardService = reportCardService;
    }

    @GetMapping
    public ResponseEntity<List<ReportCardResponse>> getReports(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                reportCardService.getParentStudentReportCards(
                        schoolId, studentId, userId(jwt)));
    }

    @GetMapping("/page")
    public ResponseEntity<org.springframework.data.domain.Page<ReportCardResponse>>
            getReportsPage(
                    @PathVariable Long schoolId,
                    @PathVariable Long studentId,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size,
                    @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                reportCardService.getParentStudentReportCardsPage(
                        schoolId, studentId, userId(jwt), page, size));
    }

    @GetMapping("/{reportCardId}")
    public ResponseEntity<ReportCardResponse> getReport(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @PathVariable Long reportCardId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                reportCardService.getParentStudentReportCard(
                        schoolId, studentId, reportCardId, userId(jwt)));
    }

    private Long userId(Jwt jwt) {
        Object id = jwt.getClaim("userId");
        if (!(id instanceof Number)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user ID is missing.");
        }
        return ((Number) id).longValue();
    }
}
