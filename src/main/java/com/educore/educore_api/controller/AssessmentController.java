package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.AssessmentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}/classes/{classId}/assessments")
public class AssessmentController {

    private final AssessmentService service;

    public AssessmentController(AssessmentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AssessmentResponse> create(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @Valid @RequestBody CreateAssessmentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            service.create(schoolId, classId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @GetMapping
    public ResponseEntity<List<AssessmentResponse>> getAll(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.getAll(
            schoolId, classId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/page")
    public ResponseEntity<Page<AssessmentResponse>> getAllPage(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PageableDefault(
                    size = 20,
                    sort = "assessmentDate",
                    direction = Sort.Direction.DESC)
            Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getAllPage(
                schoolId, classId, userId(jwt), isPlatformAdmin(jwt),
                pageable.getPageNumber(), pageable.getPageSize()));
    }

    @PutMapping("/{assessmentId}")
    public ResponseEntity<AssessmentResponse> update(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long assessmentId,
            @Valid @RequestBody UpdateAssessmentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.update(
            schoolId, classId, assessmentId, userId(jwt),
            isPlatformAdmin(jwt), request));
    }

    @DeleteMapping("/{assessmentId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long assessmentId,
            @AuthenticationPrincipal Jwt jwt) {
        service.delete(schoolId, classId, assessmentId,
            userId(jwt), isPlatformAdmin(jwt));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{assessmentId}/scores")
    public ResponseEntity<List<AssessmentScoreResponse>> recordScores(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long assessmentId,
            @Valid @RequestBody BulkAssessmentScoresRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            service.recordScores(schoolId, classId, assessmentId,
                userId(jwt), isPlatformAdmin(jwt), request));
    }

    @GetMapping("/{assessmentId}/scores")
    public ResponseEntity<List<AssessmentScoreResponse>> getScores(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long assessmentId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.getScores(
            schoolId, classId, assessmentId,
            userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/{assessmentId}/scores/page")
    public ResponseEntity<Page<AssessmentScoreResponse>> getScoresPage(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long assessmentId,
            @PageableDefault(
                    size = 20,
                    sort = "studentEnrollment.student.admissionNumber")
            Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getScoresPage(
                schoolId, classId, assessmentId, userId(jwt),
                isPlatformAdmin(jwt),
                pageable.getPageNumber(), pageable.getPageSize()));
    }

    @PutMapping("/{assessmentId}/scores/{scoreId}")
    public ResponseEntity<AssessmentScoreResponse> updateScore(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long assessmentId,
            @PathVariable Long scoreId,
            @Valid @RequestBody UpdateAssessmentScoreRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.updateScore(
            schoolId, classId, assessmentId, scoreId,
            userId(jwt), isPlatformAdmin(jwt), request));
    }

    private Long userId(Jwt jwt) {
        Object id = jwt.getClaim("userId");
        if (!(id instanceof Number)) {
            throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Authenticated user ID is missing.");
        }
        return ((Number) id).longValue();
    }

    private boolean isPlatformAdmin(Jwt jwt) {
        return "PLATFORM_ADMIN".equals(jwt.getClaimAsString("platformRole"));
    }
}
