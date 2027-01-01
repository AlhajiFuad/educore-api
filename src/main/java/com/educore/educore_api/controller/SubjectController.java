package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.SubjectService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @PostMapping("/subjects")
    public ResponseEntity<SubjectResponse> createSubject(
            @PathVariable Long schoolId,
            @Valid @RequestBody CreateSubjectRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
            subjectService.createSubject(
                schoolId, userId(jwt), isPlatformAdmin(jwt), request));
    }

    @GetMapping("/subjects")
    public ResponseEntity<List<SubjectResponse>> getSubjects(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(subjectService.getSubjects(
            schoolId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/subjects/page")
    public ResponseEntity<org.springframework.data.domain.Page<SubjectResponse>> getSubjectsPage(
            @PathVariable Long schoolId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(subjectService.getSubjectsPage(
            schoolId, userId(jwt), isPlatformAdmin(jwt), pageable));
    }

    @GetMapping("/subjects/{subjectId}")
    public ResponseEntity<SubjectResponse> getSubject(
            @PathVariable Long schoolId,
            @PathVariable Long subjectId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(subjectService.getSubject(
            schoolId, subjectId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @PutMapping("/subjects/{subjectId}")
    public ResponseEntity<SubjectResponse> updateSubject(
            @PathVariable Long schoolId,
            @PathVariable Long subjectId,
            @Valid @RequestBody UpdateSubjectRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(subjectService.updateSubject(
            schoolId, subjectId, userId(jwt), isPlatformAdmin(jwt), request));
    }

    @DeleteMapping("/subjects/{subjectId}")
    public ResponseEntity<Void> deleteSubject(
            @PathVariable Long schoolId,
            @PathVariable Long subjectId,
            @AuthenticationPrincipal Jwt jwt) {

        subjectService.deleteSubject(
            schoolId, subjectId, userId(jwt), isPlatformAdmin(jwt));

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/classes/{classId}/subjects")
    public ResponseEntity<ClassSubjectResponse> assignSubject(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @Valid @RequestBody ClassSubjectRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
            subjectService.assignSubjectToClass(
                schoolId, classId, userId(jwt), isPlatformAdmin(jwt), request));
    }

    @GetMapping("/classes/{classId}/subjects")
    public ResponseEntity<List<ClassSubjectResponse>> getClassSubjects(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(subjectService.getClassSubjects(
            schoolId, classId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/classes/{classId}/subjects/page")
    public ResponseEntity<org.springframework.data.domain.Page<ClassSubjectResponse>> getClassSubjectsPage(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(subjectService.getClassSubjectsPage(
            schoolId, classId, userId(jwt), isPlatformAdmin(jwt), pageable));
    }

    @DeleteMapping("/classes/{classId}/subjects/{assignmentId}")
    public ResponseEntity<Void> removeSubject(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long assignmentId,
            @AuthenticationPrincipal Jwt jwt) {

        subjectService.removeSubjectFromClass(
            schoolId, classId, assignmentId, userId(jwt), isPlatformAdmin(jwt));

        return ResponseEntity.noContent().build();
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