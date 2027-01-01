package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.ReportCardService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}/classes/{classId}/report-cards")
public class ReportCardController {

    private final ReportCardService reportCardService;

    public ReportCardController(ReportCardService reportCardService) {
        this.reportCardService = reportCardService;
    }

    @PostMapping("/generate")
    public ResponseEntity<List<ReportCardResponse>> generate(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @RequestParam Long termId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                reportCardService.generateClassReportCards(
                        schoolId, classId, termId,
                        userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping
    public ResponseEntity<List<ReportCardResponse>> getClassReportCards(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @RequestParam Long termId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(reportCardService.getClassReportCards(
                schoolId, classId, termId,
                userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/page")
    public ResponseEntity<org.springframework.data.domain.Page<ReportCardResponse>>
            getClassReportCardsPage(
                    @PathVariable Long schoolId,
                    @PathVariable Long classId,
                    @RequestParam Long termId,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size,
                    @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(reportCardService.getClassReportCardsPage(
                schoolId, classId, termId,
                userId(jwt), isPlatformAdmin(jwt), page, size));
    }

    @GetMapping("/{reportCardId}")
    public ResponseEntity<ReportCardResponse> getReportCard(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long reportCardId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(reportCardService.getClassReportCard(
                schoolId, classId, reportCardId,
                userId(jwt), isPlatformAdmin(jwt)));
    }

    @PatchMapping("/{reportCardId}/remarks")
    public ResponseEntity<ReportCardResponse> updateRemarks(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long reportCardId,
            @Valid @RequestBody UpdateReportCardRemarksRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(reportCardService.updateRemarks(
                schoolId, classId, reportCardId,
                userId(jwt), isPlatformAdmin(jwt), request));
    }

    @PostMapping("/{reportCardId}/publish")
    public ResponseEntity<ReportCardResponse> publish(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long reportCardId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(reportCardService.publish(
                schoolId, classId, reportCardId,
                userId(jwt), isPlatformAdmin(jwt)));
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

    private boolean isPlatformAdmin(Jwt jwt) {
        return "PLATFORM_ADMIN".equals(
                jwt.getClaimAsString("platformRole"));
    }
}
